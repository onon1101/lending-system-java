-- Move tables in place. PostgreSQL moves their indexes and owned sequences with them.

CREATE SCHEMA app_user;
ALTER TABLE public.users SET SCHEMA app_user;

CREATE SCHEMA app_auth;
ALTER TABLE public.user_auth_identities SET SCHEMA app_auth;
ALTER TABLE public.user_password_credentials SET SCHEMA app_auth;
ALTER TABLE public.roles SET SCHEMA app_auth;
ALTER TABLE public.permissions SET SCHEMA app_auth;
ALTER TABLE public.user_roles SET SCHEMA app_auth;
ALTER TABLE public.role_permissions SET SCHEMA app_auth;

CREATE SCHEMA app_item;
ALTER TABLE public.items SET SCHEMA app_item;
ALTER TABLE public.item_media SET SCHEMA app_item;

CREATE SCHEMA app_order;
ALTER TABLE public.loan_records SET SCHEMA app_order;
ALTER TABLE public.loan_media SET SCHEMA app_order;

CREATE SCHEMA app_borrower;
ALTER TABLE public.borrowers SET SCHEMA app_borrower;

CREATE SCHEMA app_platform;
ALTER TABLE public.idempotency_records SET SCHEMA app_platform;
