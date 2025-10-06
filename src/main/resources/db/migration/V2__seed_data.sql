INSERT INTO operationstypes (operationtype_id, description) VALUES
  (1, 'Normal Purchase'),
  (2, 'Purchase with installments'),
  (3, 'Withdrawal'),
  (4, 'Credit Voucher')
ON CONFLICT (operationtype_id) DO NOTHING;

INSERT INTO accounts (account_id, document_number) VALUES (1, '12345678900') ON CONFLICT DO NOTHING;
