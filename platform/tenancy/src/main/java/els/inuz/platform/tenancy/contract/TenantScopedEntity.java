package els.inuz.platform.tenancy.contract;

import els.inuz.platform.core.contract.BaseEntity;

import jakarta.persistence.*;

import org.hibernate.annotations.TenantId;

@MappedSuperclass
public abstract class TenantScopedEntity extends BaseEntity {
    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;

    public String getTenantId() {
        return tenantId;
    }
}
