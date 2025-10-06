ALTER TABLE operationstypes
ADD COLUMN IF NOT EXISTS operation_code VARCHAR(2);

UPDATE operationstypes
SET operation_code = CASE operationtype_id
  WHEN 1 THEN '01'
  WHEN 2 THEN '02'
  WHEN 3 THEN '03'
  WHEN 4 THEN '04'
  ELSE operation_code
END
WHERE operationtype_id IN (1,2,3,4);

INSERT INTO operationstypes (operationtype_id, description, operation_code) VALUES
  (1, 'Normal Purchase', '01'),
  (2, 'Purchase with installments', '02'),
  (3, 'Withdrawal', '03'),
  (4, 'Credit Voucher', '04')
ON CONFLICT (operationtype_id) DO NOTHING;

INSERT INTO accounts (account_id, document_number) VALUES (1, '12345678900') ON CONFLICT DO NOTHING;