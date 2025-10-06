CREATE TABLE IF NOT EXISTS accounts (
  account_id BIGSERIAL PRIMARY KEY,
  document_number VARCHAR(20) NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS operationstypes (
  operationtype_id INTEGER PRIMARY KEY,
  description VARCHAR(60) NOT NULL
);
CREATE TABLE IF NOT EXISTS transactions (
  transaction_id BIGSERIAL PRIMARY KEY,
  account_id BIGINT NOT NULL REFERENCES accounts(account_id),
  operationtype_id INTEGER NOT NULL REFERENCES operationstypes(operationtype_id),
  amount NUMERIC(15,2) NOT NULL,
  eventdate TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
