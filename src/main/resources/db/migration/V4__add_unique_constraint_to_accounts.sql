ALTER TABLE accounts
    ADD CONSTRAINT uq_accounts_document_number UNIQUE (document_number);

ALTER TABLE operationstypes
    ADD CONSTRAINT uq_operationstypes_operation_code UNIQUE (operation_code);
