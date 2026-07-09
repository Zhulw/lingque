CREATE TABLE tenant_wallet (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL UNIQUE,
    balance DECIMAL(12,2) NOT NULL DEFAULT 0,
    frozen_balance DECIMAL(12,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_tenant_wallet_tenant_id ON tenant_wallet(tenant_id);

CREATE TABLE recharge_order (
    id BIGSERIAL PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    tenant_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    expire_time TIMESTAMP WITH TIME ZONE NOT NULL,
    pay_time TIMESTAMP WITH TIME ZONE,
    third_trade_no VARCHAR(128),
    notify_raw TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_recharge_order_tenant_id ON recharge_order(tenant_id);
CREATE INDEX idx_recharge_order_order_no ON recharge_order(order_no);
CREATE INDEX idx_recharge_order_status ON recharge_order(status);
CREATE INDEX idx_recharge_order_expire_time ON recharge_order(expire_time);

CREATE TABLE transaction_record (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    type VARCHAR(32) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    balance_before DECIMAL(12,2) NOT NULL,
    balance_after DECIMAL(12,2) NOT NULL,
    related_order_no VARCHAR(64),
    description VARCHAR(256),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_transaction_record_tenant_id ON transaction_record(tenant_id);
CREATE INDEX idx_transaction_record_type ON transaction_record(type);
CREATE INDEX idx_transaction_record_created_at ON transaction_record(created_at);

INSERT INTO tenant_wallet (tenant_id, balance, frozen_balance)
SELECT id, 0, 0 FROM tenant WHERE id NOT IN (SELECT tenant_id FROM tenant_wallet);
