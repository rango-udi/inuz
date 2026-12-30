#!/usr/bin/env python3
"""Explicit integration fixture: PostgreSQL in Docker, application and CLI on the host.

Requires a built sample JAR, JDK 21, Python 3 and the managed local Docker socket.
Creates only synthetic credentials/data. Native CLI invocations cannot find Docker.

From the repository root, after ``./gradlew :app:sample:bootJar``, run
``python3 tools/testing/native_smoke.py``. Add ``--single-tenant`` to check a
fixed tenant or ``--separate-management`` to use a second management port.
The fixture uses /var/run/docker.sock and creates a disposable database container
and private state under ../scratch/platform-fixtures. It never uses root settings.
Cleanup retains private state when application shutdown cannot be verified;
``--keep-failed`` also retains it after a failed check with verified shutdown.
"""

import argparse
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request

# Repository root containing the launcher, settings template and built sample JAR.
ROOT = Path(__file__).resolve().parents[2]
# Pinned PostgreSQL fixture image; no production database is contacted.
IMAGE = (
    "postgres:18.7-bookworm@sha256:"
    "d010eedf02d9fddccef1645e12d6ea4154b2b412606e130bc2149740613fcbc0"
)


def main():
    """Parse fixture options, exercise native lifecycle and report checked behavior.

    Requires JAVA_HOME for a complete JDK 21 and access to the local Docker
    socket. Generates disposable passwords and keys, migrates a fresh database,
    and tests application recovery and rejection of work after dependency loss.
    Failures raise rather than reporting success; cleanup attempts to stop the
    owned application and remove the disposable container before removing state.
    """
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--separate-management",action="store_true")
    parser.add_argument("--single-tenant",action="store_true")
    parser.add_argument("--keep-failed",action="store_true")
    options=parser.parse_args()
    docker = shutil.which("docker")
    if docker is None:
        raise RuntimeError("This explicit fixture requires Docker; native runtime does not.")
    fixture_parent=ROOT.parent/"scratch"/"platform-fixtures"
    fixture_parent.mkdir(parents=True,exist_ok=True)
    fixture = Path(tempfile.mkdtemp(prefix="inuz-test-",dir=fixture_parent))
    settings = fixture / "inuz.settings"
    environment = os.environ.copy()
    # The runtime is tested with Docker absent, while the fixture retains its client path.
    java_home = environment.get("JAVA_HOME")
    if not java_home:
        raise RuntimeError("Select a complete JDK 21 using JAVA_HOME.")
    native_bin = fixture / "native-bin"
    native_bin.mkdir()
    for executable in ("bash", "dirname", "readlink"):
        source = shutil.which(executable)
        if source is None:
            raise RuntimeError(f"The native launcher requires {executable}.")
        (native_bin / executable).symlink_to(source)
    environment["PATH"] = str(Path(java_home) / "bin") + ":" + str(native_bin)
    assert shutil.which("docker", path=environment["PATH"]) is None
    docker_environment = os.environ.copy()
    for key in ["DOCKER_HOST", "DOCKER_CONTEXT", "DOCKER_TLS", "DOCKER_TLS_VERIFY", "DOCKER_CERT_PATH"]:
        docker_environment.pop(key, None)
    client = [docker, "--host=unix:///var/run/docker.sock"]
    name = "inuz-foundation-fixture-" + secrets.token_hex(6)
    password = secrets.token_urlsafe(24)
    app_password = secrets.token_urlsafe(24)
    migration_password = secrets.token_urlsafe(24)
    owner_password = secrets.token_urlsafe(24)
    owner_file=fixture/"owner-password"
    owner_file.write_text(owner_password);owner_file.chmod(0o600)
    subprocess.run([str(Path(java_home)/"bin/java"),"--source","21",str(ROOT/"tools/testing/TestKeys.java"),str(fixture)],check=True,capture_output=True)
    created = False
    safe_to_remove = False

    def cli(*arguments, expected=0):
        """Run the repository CLI against private fixture settings without Docker.

        For example, cli("health", "--app", expected=4) expects an unhealthy
        application. Return the captured CompletedProcess only for the expected
        exit code; otherwise raise with diagnostic codes, excluding raw output
        that may contain synthetic credentials. Each invocation has a 200s limit.
        """
        result = subprocess.run(
            [str(ROOT / "inuz"), "--settings", str(settings), *arguments],
            env=environment, text=True, capture_output=True, timeout=200,
        )
        if result.returncode != expected:
            # Keep diagnostic codes, excluding arbitrary output that could contain settings.
            codes = re.findall(r"INUZ-[A-Z]+-[EW][0-9]{4}", result.stderr)
            raise RuntimeError(f"CLI {arguments[0]} exited {result.returncode}; diagnostics={codes}")
        return result

    completed = False
    try:
        # A random Docker host binding may be reallocated on container restart.
        # Select an explicit free host port so recovery keeps the configured endpoint.
        with socket.socket() as available:
            available.bind(("127.0.0.1", 0))
            selected_db_port = str(available.getsockname()[1])
        result = subprocess.run(
            client + ["run", "-d", "--name", name, "-e", "POSTGRES_PASSWORD",
                      "-e", "POSTGRES_DB=inuz_fixture", "-p", "127.0.0.1:" + selected_db_port + ":18722",
                      IMAGE, "-c", "port=18722"],
            env=docker_environment | {"POSTGRES_PASSWORD": password}, capture_output=True,
        )
        if result.returncode != 0:
            raise RuntimeError("Could not create the isolated PostgreSQL fixture.")
        created = True
        for _ in range(60):
            ready = subprocess.run(
                client + ["exec", name, "pg_isready", "-U", "postgres", "-p", "18722"],
                env=docker_environment, capture_output=True,
            )
            if ready.returncode == 0:
                break
            time.sleep(0.5)
        else:
            raise RuntimeError("PostgreSQL fixture readiness timed out.")
        db_port = subprocess.check_output(
            client + ["port", name, "18722/tcp"], env=docker_environment, text=True,
        ).strip().rsplit(":", 1)[1]
        assert db_port == selected_db_port
        with socket.socket() as available:
            available.bind(("127.0.0.1", 0))
            api_port = str(available.getsockname()[1])
        sql = (
            f"CREATE ROLE inuz_app LOGIN PASSWORD '{app_password}' NOSUPERUSER NOBYPASSRLS; "
            f"CREATE ROLE inuz_migration LOGIN PASSWORD '{migration_password}' NOSUPERUSER NOBYPASSRLS; "
            "GRANT CREATE ON DATABASE inuz_fixture TO inuz_migration;"
        )
        result = subprocess.run(
            client + ["exec", "-i", name, "psql", "-U", "postgres", "-p", "18722",
                      "-d", "inuz_fixture", "-v", "ON_ERROR_STOP=1"],
            env=docker_environment, input=sql, text=True, capture_output=True,
        )
        if result.returncode != 0:
            raise RuntimeError("Fixture role setup failed.")
        changes = {
            "INUZ_PROJECT_NAME": name, "INUZ_DB_PORT": db_port,
            "INUZ_API_PORT": api_port, "INUZ_API_HOST_PORT": api_port,
            "INUZ_DB_NAME": "inuz_fixture", "INUZ_DB_PASSWORD": app_password,
            "INUZ_DB_SSL_MODE": "disable",
            "INUZ_APP_JAR": str(ROOT / "app/sample/build/libs/inuz-app-sample.jar"),
            "INUZ_START_TIMEOUT_SECONDS": "60", "INUZ_STOP_TIMEOUT_SECONDS": "15",
            "INUZ_LOG_CONSOLE_ENABLED": "false",
            "INUZ_DB_MIGRATION_PASSWORD":migration_password,
            "INUZ_JWT_PRIVATE_KEY_FILE":str(fixture/"private.pem"),
            "INUZ_JWT_PUBLIC_KEY_FILE":str(fixture/"public.pem"),
            "INUZ_TENANCY_MODE":"multi",
            "INUZ_FIXED_TENANT_ID":"tenant-a",
            "INUZ_BCRYPT_STRENGTH":"10",
            "INUZ_IAM_REGISTRATION_ENABLED":"true",
            "INUZ_API_RATE_LIMIT_REQUESTS":"500",
            "INUZ_LOGIN_RATE_LIMIT_REQUESTS":"100",
            "INUZ_GRAPHQL_TIMEOUT_SECONDS":"3",

        }
        if options.separate_management:
            with socket.socket() as available:
                available.bind(("127.0.0.1",0))
                changes["INUZ_MANAGEMENT_PORT"]=str(available.getsockname()[1])
            changes["INUZ_MANAGEMENT_SEPARATE_PORT"]="true"
        content = (ROOT / "inuz.settings.template").read_text()
        for key, value in changes.items():
            content = re.sub(r"(?m)^" + key + r"=.*$", lambda _, k=key, v=value: k + "=" + v, content)
        # The parent directory is private, and the settings file is protected before use.
        settings.write_text(content)
        settings.chmod(0o600)
        cli("config", "validate")
        cli("start","--app","--wait",expected=4)
        cli("db","migrate","--dry-run")
        cli("db","migrate")
        cli("db","migrate")
        cli("db","status")
        cli("iam","bootstrap","--username","owner-a","--password-file",str(owner_file),"--tenant","tenant-a")
        cli("iam","bootstrap","--username","owner-b","--password-file",str(owner_file),"--tenant","tenant-b")
        if options.single_tenant:
            settings.write_text(settings.read_text().replace("INUZ_TENANCY_MODE=multi","INUZ_TENANCY_MODE=single"))
        cli("start", "--app", "--wait")
        cli("status", "--app")
        cli("health", "--app")
        cli("ps", "--running")
        request = urllib.request.Request(
            f"http://127.0.0.1:{api_port}/graphql",
            data=b'{"query":"{ foundationStatus }"}', headers={"Content-Type": "application/json"},
        )
        try:
            urllib.request.urlopen(request, timeout=5)
            raise AssertionError("The closed GraphQL API accepted an external request.")
        except urllib.error.HTTPError as failure:
            assert failure.code in (401, 403)
        query_url=f"http://127.0.0.1:{api_port}/graphql?query=%7BfoundationStatus%7D"
        try:
            urllib.request.urlopen(query_url,timeout=5)
            raise AssertionError("The closed GraphQL API accepted a GET request.")
        except urllib.error.HTTPError as failure:
            assert failure.code in (401,403,405)
        from platform_assertions import exercise
        platform_results=exercise(api_port,owner_password,options.single_tenant,client,name,docker_environment,app_password,restart=lambda:(cli("stop","--app"),cli("start","--app","--wait")))
        cli("start", "--app", "--wait")
        previous = settings.read_bytes()
        cli("bootstrap", "--env")
        assert settings.read_bytes() == previous
        cli("logs", "--label", "[CLI]", "--tail", "5")
        events = []
        for segment in (fixture / ".inuz/logs").rglob("*.log"):
            for line in segment.read_text().splitlines():
                assert all(secret not in line for secret in [app_password,password,migration_password,owner_password])
                events.append(json.loads(line))
        assert any(event["tag"] == "[CLI]" for event in events)
        assert any(event["package"] == "platform.core" for event in events)
        subprocess.run(client + ["stop", name], env=docker_environment, check=True, capture_output=True)
        cli("health", "--app", expected=4)
        subprocess.run(client + ["start",name],env=docker_environment,check=True,capture_output=True)
        assert subprocess.check_output(client + ["port", name, "18722/tcp"], env=docker_environment, text=True).strip().rsplit(":", 1)[1] == db_port
        for _ in range(60):
            if subprocess.run(client+["exec",name,"pg_isready","-U","postgres","-p","18722"],env=docker_environment,capture_output=True).returncode==0:break
            time.sleep(.5)
        else:raise RuntimeError("Fixture database did not restart")
        cli("stop","--app")
        cli("start","--app","--wait")
        socket_file=fixture/".inuz/runtime/logs.sock"
        socket_file.rename(socket_file.with_suffix(".blocked"))
        try:
            request=urllib.request.Request(f"http://127.0.0.1:{api_port}/auth/login",data=b'{"username":"unused","password":"unused","tenantId":"tenant-a"}',headers={"Content-Type":"application/json"})
            try:
                urllib.request.urlopen(request,timeout=10)
                raise AssertionError("New work was accepted without required file logging")
            except urllib.error.HTTPError as failure:
                assert failure.code==503
                assert json.loads(failure.read())["code"].startswith("INUZ-LOGGING-")
        finally:
            socket_file.with_suffix(".blocked").rename(socket_file)
        cli("stop", "--app")
        assert "STOPPED" in cli("status", "--app").stdout
        print(json.dumps({"native_without_docker_on_path": True, "postgresql": "18.7",
                          "restricted_role": True,"missing_schema_rejected":True, "readiness_query": True, "unauthenticated_graphql_rejected": True,
                          "platform":platform_results,
                          "idempotent_start": True, "settings_preserved": True,
                          "shared_jsonl_events": len(events), "database_loss_rejected": True,
                          "owned_stop": True,"logging_loss_rejected":True,"separate_management":options.separate_management}, indent=2))
        completed = True
    finally:
        if settings.exists():
            try:
                cli("stop", "--app")
                safe_to_remove = True
            except Exception:
                print(f"Cleanup could not verify process shutdown; private state retained at {fixture}")
        else:
            safe_to_remove = True
        if created:
            subprocess.run(client + ["rm", "-fv", name], env=docker_environment, capture_output=True)
        if safe_to_remove and (completed or not options.keep_failed):
            shutil.rmtree(fixture)
        elif not completed:
            print(f"Private failed fixture retained at {fixture}")


if __name__ == "__main__":
    main()
