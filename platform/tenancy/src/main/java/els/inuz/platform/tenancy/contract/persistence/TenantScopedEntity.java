package els.inuz.platform.tenancy.contract.persistence;

import els.inuz.platform.core.contract.persistence.BaseEntity;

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
