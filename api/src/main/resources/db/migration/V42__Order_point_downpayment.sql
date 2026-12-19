-- downpayment: backoffice flag on an order point — the guests of this table/reservation
-- have paid a downpayment (avans). Informational; set per table next to the nickname.
ALTER TABLE order_point ADD COLUMN downpayment BOOLEAN NOT NULL DEFAULT FALSE;
