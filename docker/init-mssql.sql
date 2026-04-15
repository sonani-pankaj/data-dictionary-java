-- Sample SQL Server schema for Data Dictionary testing

-- Create database
IF DB_ID('SampleDB') IS NULL
    CREATE DATABASE SampleDB;
GO

USE SampleDB;
GO

-- Create schemas
IF NOT EXISTS (SELECT * FROM sys.schemas WHERE name = 'hr')
    EXEC('CREATE SCHEMA hr');
GO

IF NOT EXISTS (SELECT * FROM sys.schemas WHERE name = 'finance')
    EXEC('CREATE SCHEMA finance');
GO

-- hr schema
CREATE TABLE hr.employees (
    employee_id   INT IDENTITY(1,1) PRIMARY KEY,
    first_name    NVARCHAR(100) NOT NULL,
    last_name     NVARCHAR(100) NOT NULL,
    email         NVARCHAR(255) NOT NULL,
    phone         NVARCHAR(20),
    ssn           NVARCHAR(11),
    hire_date     DATE NOT NULL DEFAULT GETDATE(),
    salary        DECIMAL(12,2),
    department_id INT,
    is_active     BIT DEFAULT 1
);

CREATE TABLE hr.departments (
    department_id INT IDENTITY(1,1) PRIMARY KEY,
    name          NVARCHAR(100) NOT NULL,
    manager_id    INT,
    budget        DECIMAL(14,2)
);

ALTER TABLE hr.employees
    ADD CONSTRAINT FK_employees_department
    FOREIGN KEY (department_id) REFERENCES hr.departments(department_id);

ALTER TABLE hr.departments
    ADD CONSTRAINT FK_departments_manager
    FOREIGN KEY (manager_id) REFERENCES hr.employees(employee_id);

CREATE TABLE hr.time_off (
    id            INT IDENTITY(1,1) PRIMARY KEY,
    employee_id   INT NOT NULL REFERENCES hr.employees(employee_id),
    start_date    DATE NOT NULL,
    end_date      DATE NOT NULL,
    type          NVARCHAR(30) DEFAULT 'vacation',
    status        NVARCHAR(20) DEFAULT 'pending'
);

-- finance schema
CREATE TABLE finance.accounts (
    account_id    INT IDENTITY(1,1) PRIMARY KEY,
    account_number NVARCHAR(20) UNIQUE NOT NULL,
    account_name  NVARCHAR(200) NOT NULL,
    account_type  NVARCHAR(50),
    balance       DECIMAL(14,2) DEFAULT 0,
    credit_card   NVARCHAR(19),
    created_at    DATETIME2 DEFAULT GETDATE()
);

CREATE TABLE finance.transactions (
    transaction_id INT IDENTITY(1,1) PRIMARY KEY,
    account_id     INT NOT NULL REFERENCES finance.accounts(account_id),
    amount         DECIMAL(12,2) NOT NULL,
    type           NVARCHAR(20) NOT NULL,
    description    NVARCHAR(500),
    transaction_date DATETIME2 DEFAULT GETDATE()
);

CREATE TABLE finance.invoices (
    invoice_id    INT IDENTITY(1,1) PRIMARY KEY,
    invoice_number NVARCHAR(50) UNIQUE NOT NULL,
    account_id    INT NOT NULL REFERENCES finance.accounts(account_id),
    amount        DECIMAL(12,2) NOT NULL,
    due_date      DATE NOT NULL,
    paid_date     DATE,
    status        NVARCHAR(20) DEFAULT 'outstanding'
);

-- Seed data
INSERT INTO hr.departments (name, budget) VALUES
    ('Engineering', 500000.00),
    ('Marketing', 200000.00);

INSERT INTO hr.employees (first_name, last_name, email, hire_date, salary, department_id) VALUES
    ('John', 'Doe', 'john.doe@company.com', '2020-03-15', 95000.00, 1),
    ('Jane', 'Roe', 'jane.roe@company.com', '2021-07-01', 88000.00, 2),
    ('Sam', 'Lee', 'sam.lee@company.com', '2022-01-10', 105000.00, 1);

UPDATE hr.departments SET manager_id = 1 WHERE department_id = 1;
UPDATE hr.departments SET manager_id = 2 WHERE department_id = 2;

INSERT INTO finance.accounts (account_number, account_name, account_type, balance) VALUES
    ('ACC-1001', 'Operating Account', 'checking', 125000.00),
    ('ACC-1002', 'Payroll Account', 'checking', 340000.00);
GO
