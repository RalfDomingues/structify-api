\getenv app_user STRUCTIFY_APP_USER
\getenv app_password STRUCTIFY_APP_PASSWORD
\getenv database_name POSTGRES_DB

CREATE ROLE :"app_user"
  LOGIN
  NOSUPERUSER
  NOCREATEDB
  NOCREATEROLE
  NOREPLICATION
  NOBYPASSRLS
  PASSWORD :'app_password';

GRANT CONNECT ON DATABASE :"database_name" TO :"app_user";
GRANT USAGE, CREATE ON SCHEMA public TO :"app_user";