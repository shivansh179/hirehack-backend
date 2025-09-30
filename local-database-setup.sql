-- Local Database Setup Script for HireHack
-- Run this script as PostgreSQL superuser to set up local database

-- Create database
DROP DATABASE IF EXISTS hirehack;
CREATE DATABASE hirehack;

-- Connect to the hirehack database
\c hirehack;

-- Grant privileges on the public schema
GRANT ALL PRIVILEGES ON SCHEMA public TO postgres;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO postgres;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO postgres;

-- Set default privileges for future objects
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON TABLES TO postgres;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON SEQUENCES TO postgres;

-- Display success message
\echo 'Database "hirehack" created successfully!';
\echo 'User: postgres';
\echo 'Password: hirehack@123';
\echo '';
\echo 'Run your Spring Boot application to execute Flyway migrations automatically.';
