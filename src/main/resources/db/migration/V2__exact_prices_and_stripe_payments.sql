-- 1. Ceny jako dokładne kwoty w złotych (do grosza) zamiast liczb zmiennoprzecinkowych.
ALTER TABLE courses ALTER COLUMN price TYPE numeric(10, 2) USING round(price::numeric, 2);
ALTER TABLE orders ALTER COLUMN amount TYPE numeric(10, 2) USING round(amount::numeric, 2);

-- 2. Dane dostawcy płatności przy zamówieniu (sesja Stripe Checkout i płatność).
ALTER TABLE orders ADD COLUMN payment_provider character varying(32);
ALTER TABLE orders ADD COLUMN provider_session_id character varying(255);
ALTER TABLE orders ADD COLUMN provider_payment_id character varying(255);
ALTER TABLE orders ADD CONSTRAINT uk_orders_provider_session_id UNIQUE (provider_session_id);

-- 3. Opisy kursów i lekcji bez limitu 255 znaków (wzory, dłuższe wprowadzenia).
ALTER TABLE courses ALTER COLUMN description TYPE text;
ALTER TABLE lessons ALTER COLUMN description TYPE text;
