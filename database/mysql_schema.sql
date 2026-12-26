-- ============================================================================
-- Workers Committee & Employees App — MySQL Schema
-- ----------------------------------------------------------------------------
-- Target : MySQL 8+ (InnoDB, utf8mb4) — matches the Spring Boot backend in
--           committee-backend (JPA entities, Hibernate ddl-auto=update).
-- Purpose: Complete DDL covering the ADMIN FEATURES and FINANCE MODULE:
--            Admin: members (add/remove), announcements (publish), meetings
--                   (create/manage/cancel), documents & circulars (PDF),
--                   push notifications, complaints (status updates).
--            Finance: account management, income/expense records, transaction
--                   history, receipt & payment tracking, financial reports,
--                   PDF & Excel export.
-- NOTE   : Run on an EMPTY database first, OR let Hibernate create the base
--           tables (ddl-auto=update) and run only the migration section at
--           the bottom for the newly added columns/tables.
-- ============================================================================

create database if not exists workers_committee_db
  character set utf8mb4
  collate utf8mb4_unicode_ci;

use workers_committee_db;

-- ----------------------------------------------------------------------------
-- 0. SHARED NAMING / ENGINE HELPERS (optional, informative)
-- ----------------------------------------------------------------------------
-- Every table below uses InnoDB + utf8mb4 for full Unicode (Tamil) support.

-- ============================================================================
-- PART A — ADMIN FEATURES
-- ============================================================================

-- ----------------------------------------------------------------------------
-- A1. MEMBERS  (Add / Remove Members)
-- ----------------------------------------------------------------------------
-- "Remove" is a SOFT delete (is_active=false + removed metadata) so records,
-- complaints, and financial history stay intact. Optionally hard-delete with
-- the stored procedure at the bottom.
create table if not exists members (
  id                    bigint not null auto_increment,
  employee_id           varchar(50)  not null,
  full_name             varchar(255) not null,
  department            varchar(255) not null,
  phone_number          varchar(20)  unique,
  email                 varchar(255) unique,
  password_hash         varchar(255) not null,
  role                  varchar(20)  not null default 'MEMBER',   -- ADMIN | MEMBER
  committee_role        varchar(50),                                -- e.g. PRESIDENT, SECRETARY, TREASURER, MEMBER
  preferred_language    varchar(10)  default 'EN',                  -- EN | TA
  profile_photo_url     varchar(500),
  date_of_birth         date,
  wedding_anniversary   date,
  -- SOFT-DELETE / activation
  is_active             boolean      not null default true,
  removed_at            datetime     null,
  removed_by_id         bigint       null,
  removed_reason        varchar(500) null,
  created_at            datetime     not null default current_timestamp,
  updated_at            datetime     not null default current_timestamp on update current_timestamp,
  primary key (id),
  unique key uk_members_employee_id (employee_id),
  key idx_members_department (department),
  key idx_members_active (is_active)
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- A2. ANNOUNCEMENTS  (Publish Announcements)
-- ----------------------------------------------------------------------------
create table if not exists announcements (
  id             bigint not null auto_increment,
  title          varchar(255) not null,
  content        text not null,
  category       varchar(30)  default 'GENERAL',   -- GENERAL | URGENT | EVENT | CIRCULAR
  attachment_url varchar(500),
  is_active      boolean      not null default true,
  posted_by_id   bigint       not null,
  expires_at     datetime,
  created_at     datetime     not null default current_timestamp,
  updated_at     datetime     not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_announcements_pub (created_at),
  key idx_announcements_cat (category),
  constraint fk_announcements_by foreign key (posted_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- A3. MEETINGS  (Create & Manage Meetings — incl. Edit / Cancel)
-- ----------------------------------------------------------------------------
create table if not exists meetings (
  id             bigint not null auto_increment,
  title          varchar(255) not null,
  description    text,
  meeting_date   datetime     not null,
  venue          varchar(255),
  meeting_link   varchar(500),
  status         varchar(20)  not null default 'SCHEDULED',  -- SCHEDULED | COMPLETED | CANCELLED | RESCHEDULED
  cancel_reason  varchar(500),
  qr_code_token  varchar(64)  unique,
  minutes_doc_url varchar(500),
  created_by_id  bigint       not null,
  created_at     datetime     not null default current_timestamp,
  updated_at     datetime     not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_meetings_date (meeting_date),
  key idx_meetings_status (status),
  constraint fk_meetings_by foreign key (created_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- QR attendance check-in
create table if not exists meeting_attendance (
  id             bigint not null auto_increment,
  meeting_id     bigint not null,
  member_id      bigint not null,
  checked_in_at  datetime not null default current_timestamp,
  primary key (id),
  unique key uk_attendance (meeting_id, member_id),
  constraint fk_att_meeting foreign key (meeting_id) references meetings (id) on delete cascade,
  constraint fk_att_member  foreign key (member_id)  references members  (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

-- QR attendance sessions (office QR attendance with rotating tokens)
create table if not exists attendance_sessions (
  id             bigint not null auto_increment,
  active         boolean not null default true,
  started_at     datetime not null default current_timestamp,
  closed_at      datetime null,
  started_by_id  bigint not null,
  created_at     datetime not null default current_timestamp,
  updated_at     datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_sessions_active (active),
  constraint fk_sessions_by foreign key (started_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- Check-ins recorded against an attendance session
create table if not exists attendance (
  id               bigint not null auto_increment,
  session_id       bigint not null,
  member_id        bigint not null,
  qr_token         varchar(255),
  latitude         double,
  longitude        double,
  distance_meters  double,
  check_in_method  varchar(20) not null default 'SELF_SCAN',
  checked_in_at    datetime not null default current_timestamp,
  created_at       datetime not null default current_timestamp,
  updated_at       datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  unique key uk_attendance_session_member (session_id, member_id),
  constraint fk_att_session foreign key (session_id) references attendance_sessions (id) on delete cascade,
  constraint fk_att_member2 foreign key (member_id)  references members (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- A4. DOCUMENTS & CIRCULARS  (Upload PDF Documents & Circulars)
-- ----------------------------------------------------------------------------
create table if not exists documents (
  id            bigint not null auto_increment,
  title         varchar(255) not null,
  description   text,
  document_url  varchar(500),
  file_url      varchar(500) not null,
  file_type     varchar(20)  default 'PDF',        -- PDF | XLSX | DOCX | IMAGE | OTHER
  file_size_kb  int,
  category      varchar(30)  not null default 'CIRCULAR',  -- CIRCULAR | POLICY | LABOUR_LAW | MINUTES | OTHER
  uploaded_by_id bigint      not null,
  created_at    datetime     not null default current_timestamp,
  updated_at    datetime     not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_documents_cat (category),
  constraint fk_documents_by foreign key (uploaded_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- A5. PUSH NOTIFICATIONS  (Send Push Notifications)
-- ----------------------------------------------------------------------------
-- Device tokens registered by the app on each member's phone/device.
create table if not exists push_tokens (
  id          bigint not null auto_increment,
  member_id   bigint not null,
  token       varchar(500) not null,
  platform    varchar(10) default 'ANDROID',       -- ANDROID | IOS | WEB
  created_at  datetime not null default current_timestamp,
  primary key (id),
  unique key uk_push_token (member_id, token),
  constraint fk_push_member foreign key (member_id) references members (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

-- Outbound push messages (admin sent / scheduled) + delivery audit.
create table if not exists push_messages (
  id             bigint not null auto_increment,
  title          varchar(255) not null,
  body           text not null,
  image_url      varchar(500),
  target_type    varchar(20) not null default 'ALL',  -- ALL | ROLE | DEPARTMENT | SINGLE
  target_value   varchar(255),                        -- e.g. role name, department, member id
  sent_by_id     bigint not null,
  status         varchar(20) not null default 'PENDING', -- PENDING | SENT | PARTIAL | FAILED
  success_count  int not null default 0,
  failure_count  int not null default 0,
  scheduled_at   datetime,
  sent_at        datetime,
  created_at     datetime not null default current_timestamp,
  primary key (id),
  key idx_push_status (status),
  constraint fk_push_by foreign key (sent_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- Per-device delivery record.
create table if not exists push_deliveries (
  id           bigint not null auto_increment,
  message_id   bigint not null,
  token_id     bigint not null,
  delivered    boolean not null default false,
  delivered_at datetime,
  error_text   varchar(500),
  primary key (id),
  unique key uk_delivery (message_id, token_id),
  constraint fk_del_msg  foreign key (message_id) references push_messages (id) on delete cascade,
  constraint fk_del_token foreign key (token_id)  references push_tokens   (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

-- Optionally wire announcements -> push broadcast. If you want every
-- announcement to also trigger a push, add announcement_id below:
-- alter table push_messages add column announcement_id bigint null;
-- alter table push_messages add constraint fk_push_announcement
--   foreign key (announcement_id) references announcements (id);

-- ----------------------------------------------------------------------------
-- A6. COMPLAINTS  (Update Complaint Status)
-- ----------------------------------------------------------------------------
create table if not exists complaints (
  id             bigint not null auto_increment,
  title          varchar(255) not null,
  description    text not null,
  category       varchar(50) default 'OTHER',        -- SAFETY | WAGES | HARASSMENT | FACILITIES | OTHER
  status         varchar(20) not null default 'PENDING',  -- PENDING | IN_PROGRESS | RESOLVED | REJECTED
  priority       varchar(10) default 'NORMAL',       -- LOW | NORMAL | HIGH | CRITICAL
  attachment_url varchar(500),
  is_anonymous   boolean not null default false,
  assigned_to_id bigint null,
  member_id      bigint not null,
  created_at     datetime not null default current_timestamp,
  updated_at     datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_complaints_status (status),
  key idx_complaints_member (member_id),
  constraint fk_complaints_member foreign key (member_id) references members (id),
  constraint fk_complaints_assignee foreign key (assigned_to_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- Full audit trail of every status change (who & when & remarks).
create table if not exists complaint_status_history (
  id            bigint not null auto_increment,
  complaint_id  bigint not null,
  status        varchar(20) not null,
  remarks       varchar(500),
  changed_by_id bigint,
  changed_at    datetime not null default current_timestamp,
  primary key (id),
  key idx_csh_complaint (complaint_id),
  constraint fk_csh_complaint foreign key (complaint_id) references complaints (id) on delete cascade,
  constraint fk_csh_by foreign key (changed_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- ============================================================================
-- PART B — FINANCE MODULE
-- ============================================================================

-- ----------------------------------------------------------------------------
-- B1. ACCOUNT MANAGEMENT
-- ----------------------------------------------------------------------------
create table if not exists finance_accounts (
  id              bigint not null auto_increment,
  name            varchar(255) not null,
  account_type    varchar(30) default 'CASH',    -- CASH | BANK | UPI
  account_number  varchar(100),                  -- last digits / masked
  bank_name       varchar(255),
  upi_id          varchar(255),
  opening_balance decimal(14,2) not null default 0.00,
  is_active       boolean not null default true,
  created_at      datetime not null default current_timestamp,
  updated_at      datetime not null default current_timestamp on update current_timestamp,
  primary key (id)
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- B2. INCOME & EXPENSE CATEGORIES
-- ----------------------------------------------------------------------------
create table if not exists finance_categories (
  id          bigint not null auto_increment,
  name        varchar(255) not null,
  type        varchar(10) not null,             -- INCOME | EXPENSE
  is_default  boolean not null default false,
  primary key (id)
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- B3. INCOME & EXPENSE RECORDS + TRANSACTION HISTORY + RECEIPT/PAYMENT TRACKING
-- ----------------------------------------------------------------------------
-- Stores every income/expense. Includes payment & receipt tracking fields.
create table if not exists finance_transactions (
  id               bigint not null auto_increment,
  title            varchar(255) not null,
  description      text,
  amount           decimal(14,2) not null,
  type             varchar(10) not null,           -- INCOME | EXPENSE
  transaction_date date not null,
  account_id       bigint,
  category_id      bigint,
  -- Payment & receipt tracking
  payment_method   varchar(20) default 'CASH',     -- CASH | BANK | UPI
  bank_ref         varchar(100),                   -- transaction/UTR reference
  upi_id           varchar(255),                   -- VPA used
  upi_ref          varchar(100),                   -- UPI reference number
  counterparty     varchar(255),                   -- who paid / who was paid (member or org)
  receipt_url      varchar(500),                   -- scanned receipt / proof (Storage)
  is_reconciled    boolean not null default false, -- reconciled with bank statement
  reconciled_at    datetime,
  notes            text,
  recorded_by_id   bigint not null,
  created_at       datetime not null default current_timestamp,
  updated_at       datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_finance_tx_date (transaction_date),
  key idx_finance_tx_type (type),
  key idx_finance_tx_account (account_id),
  key idx_finance_tx_category (category_id),
  constraint fk_fin_tx_account  foreign key (account_id)  references finance_accounts   (id),
  constraint fk_fin_tx_category foreign key (category_id) references finance_categories  (id),
  constraint fk_fin_tx_recorded foreign key (recorded_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- Separate receipt/payment documents linkable to one or many transactions.
create table if not exists finance_receipts (
  id              bigint not null auto_increment,
  receipt_no      varchar(50) not null,
  receipt_date    date not null,
  direction       varchar(10) not null,          -- RECEIPT (money in) | PAYMENT (money out)
  from_to         varchar(255),                  -- payer / payee name
  amount          decimal(14,2) not null,
  payment_method  varchar(20) default 'CASH',
  document_url    varchar(500),                  -- PDF/image of the receipt
  recorded_by_id  bigint not null,
  created_at      datetime not null default current_timestamp,
  primary key (id),
  unique key uk_receipt_no (receipt_no)
) engine=InnoDB default charset=utf8mb4;

-- Link a finance transaction to one or more receipts (many-to-many).
create table if not exists finance_receipt_transactions (
  receipt_id      bigint not null,
  transaction_id  bigint not null,
  primary key (receipt_id, transaction_id),
  constraint fk_frt_receipt      foreign key (receipt_id)     references finance_receipts (id) on delete cascade,
  constraint fk_frt_transaction  foreign key (transaction_id) references finance_transactions (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- B4. FINANCIAL REPORTS (pre-computed snapshots for reports & PDF/Excel export)
-- ----------------------------------------------------------------------------
create table if not exists finance_report_snapshots (
  id               bigint not null auto_increment,
  report_type      varchar(30) not null,   -- INCOME_STATEMENT | EXPENSE_REPORT | BALANCE_SHEET | SUMMARY
  period_start     date not null,
  period_end       date not null,
  total_income     decimal(14,2) not null default 0.00,
  total_expense    decimal(14,2) not null default 0.00,
  net_balance      decimal(14,2) not null default 0.00,
  data             json,                   -- full row-level snapshot for PDF/Excel
  generated_by_id  bigint not null,
  generated_at     datetime not null default current_timestamp,
  export_format    varchar(10),            -- PDF | XLSX
  primary key (id),
  key idx_report_period (period_start, period_end)
) engine=InnoDB default charset=utf8mb4;

-- ----------------------------------------------------------------------------
-- B5. LOAN APPLICATION MODULE  (Emergency Loan Application + sequential approval)
-- ----------------------------------------------------------------------------
create table if not exists loan_applications (
  id                    bigint not null auto_increment,
  application_no        varchar(40) not null,
  emp_no                varchar(50),
  dept                  varchar(255),
  emp_name              varchar(255),
  mobile_no             varchar(20),
  application_date      date,
  loan_credit_date      date,
  loan_closing_date     date,
  reason                text,
  amount                decimal(14,2),
  amount_in_words       varchar(500),
  acknowledged_signature boolean not null default true,
  status                varchar(20) not null default 'PENDING',  -- PENDING | APPROVED | REJECTED
  current_stage         varchar(20) not null default 'TREASURER',-- TREASURER | SECRETARY | PRESIDENT
  treasurer_status      varchar(20) not null default 'PENDING',
  treasurer_remarks     varchar(500),
  treasurer_by          varchar(255),
  treasurer_at          date,
  secretary_status      varchar(20) not null default 'PENDING',
  secretary_remarks     varchar(500),
  secretary_by          varchar(255),
  secretary_at          date,
  president_status      varchar(20) not null default 'PENDING',
  president_remarks     varchar(500),
  president_by          varchar(255),
  president_at          date,
  member_id             bigint not null,
  created_at            datetime not null default current_timestamp,
  updated_at            datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  unique key uk_loan_application_no (application_no),
  key idx_loans_member (member_id),
  key idx_loans_stage (current_stage, status),
  constraint fk_loans_member foreign key (member_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- Notifications raised to the applicant when their loan status changes
create table if not exists loan_notifications (
  id          bigint not null auto_increment,
  loan_id     bigint not null,
  member_id   bigint not null,
  message     varchar(500) not null,
  is_read     boolean not null default false,
  created_at  datetime not null default current_timestamp,
  updated_at  datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_loan_notif_member (member_id, is_read),
  constraint fk_loan_notif_member foreign key (member_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- ============================================================================
-- PART C — SEED / REFERENCE DATA
-- ============================================================================
insert ignore into finance_categories (name, type, is_default) values
  ('Membership Fee','INCOME',true),
  ('Donation','INCOME',true),
  ('Interest','INCOME',true),
  ('Event Expense','EXPENSE',true),
  ('Welfare Support','EXPENSE',true),
  ('Stationery','EXPENSE',true),
  ('Travel','EXPENSE',true),
  ('Other','EXPENSE',true);

insert ignore into finance_accounts (name, account_type) values
  ('Cash (Petty)','CASH'),
  ('Committee Bank Account','BANK');

-- ============================================================================
-- PART D — MIGRATIONS (run later against an existing Hibernate-created DB)
-- ============================================================================
-- If you let Hibernate (ddl-auto=update) create the base tables first, run
-- ONLY the statements below to add the columns/tables introduced above for
-- the new features. They are idempotent-safe (guarded with information_schema
-- checks) so you can run them anytime.

-- D1. Members: soft-delete & removal metadata
set @col_exists := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'members' and column_name = 'is_active');
set @ddl := if(@col_exists = 0,
  'alter table members add column is_active boolean not null default true', 'select 1');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;

set @col_exists := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'members' and column_name = 'removed_at');
set @ddl := if(@col_exists = 0,
  'alter table members add column removed_at datetime null, add column removed_by_id bigint null, add column removed_reason varchar(500) null',
  'select 1');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;

-- D2. Meetings: manage/cancel columns
set @col_exists := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'meetings' and column_name = 'status');
set @ddl := if(@col_exists = 0,
  'alter table meetings add column status varchar(20) not null default ''SCHEDULED'', add column cancel_reason varchar(500), add column qr_code_token varchar(64) unique, add column minutes_doc_url varchar(500)',
  'select 1');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;

-- D3. Complaints: audit table
create table if not exists complaint_status_history (
  id            bigint not null auto_increment,
  complaint_id  bigint not null,
  status        varchar(20) not null,
  remarks       varchar(500),
  changed_by_id bigint,
  changed_at    datetime not null default current_timestamp,
  primary key (id),
  key idx_csh_complaint (complaint_id),
  constraint fk_csh_complaint foreign key (complaint_id) references complaints (id) on delete cascade,
  constraint fk_csh_by foreign key (changed_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

-- D4. Announcements: category & expiry (optional convenience)
set @col_exists := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'announcements' and column_name = 'category');
set @ddl := if(@col_exists = 0,
  'alter table announcements add column category varchar(30) default ''GENERAL'', add column attachment_url varchar(500), add column expires_at datetime',
  'select 1');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;

-- D5. Documents: file metadata (optional convenience)
set @col_exists := (
  select count(*)
  from information_schema.columns
  where table_schema = database()
    and table_name = 'documents' and column_name = 'file_type');
set @ddl := if(@col_exists = 0,
  'alter table documents add column file_type varchar(20) default ''PDF'', add column file_size_kb int',
  'select 1');
prepare stmt from @ddl; execute stmt; deallocate prepare stmt;

-- D6. New push-notification tables
create table if not exists push_tokens (
  id          bigint not null auto_increment,
  member_id   bigint not null,
  token       varchar(500) not null,
  platform    varchar(10) default 'ANDROID',
  created_at  datetime not null default current_timestamp,
  primary key (id),
  unique key uk_push_token (member_id, token),
  constraint fk_push_member foreign key (member_id) references members (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

create table if not exists push_messages (
  id             bigint not null auto_increment,
  title          varchar(255) not null,
  body           text not null,
  image_url      varchar(500),
  target_type    varchar(20) not null default 'ALL',
  target_value   varchar(255),
  sent_by_id     bigint not null,
  status         varchar(20) not null default 'PENDING',
  success_count  int not null default 0,
  failure_count  int not null default 0,
  scheduled_at   datetime,
  sent_at        datetime,
  created_at     datetime not null default current_timestamp,
  primary key (id),
  key idx_push_status (status),
  constraint fk_push_by foreign key (sent_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists push_deliveries (
  id           bigint not null auto_increment,
  message_id   bigint not null,
  token_id     bigint not null,
  delivered    boolean not null default false,
  delivered_at datetime,
  error_text   varchar(500),
  primary key (id),
  unique key uk_delivery (message_id, token_id),
  constraint fk_del_msg  foreign key (message_id) references push_messages (id) on delete cascade,
  constraint fk_del_token foreign key (token_id)  references push_tokens   (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

-- D7. Finance tables
create table if not exists finance_accounts (
  id              bigint not null auto_increment,
  name            varchar(255) not null,
  account_type    varchar(30) default 'CASH',
  account_number  varchar(100),
  bank_name       varchar(255),
  upi_id          varchar(255),
  opening_balance decimal(14,2) not null default 0.00,
  is_active       boolean not null default true,
  created_at      datetime not null default current_timestamp,
  updated_at      datetime not null default current_timestamp on update current_timestamp,
  primary key (id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists finance_categories (
  id          bigint not null auto_increment,
  name        varchar(255) not null,
  type        varchar(10) not null,
  is_default  boolean not null default false,
  primary key (id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists finance_transactions (
  id               bigint not null auto_increment,
  title            varchar(255) not null,
  description      text,
  amount           decimal(14,2) not null,
  type             varchar(10) not null,
  transaction_date date not null,
  account_id       bigint,
  category_id      bigint,
  payment_method   varchar(20) default 'CASH',
  bank_ref         varchar(100),
  upi_id           varchar(255),
  upi_ref          varchar(100),
  counterparty     varchar(255),
  receipt_url      varchar(500),
  is_reconciled    boolean not null default false,
  reconciled_at    datetime,
  notes            text,
  recorded_by_id   bigint not null,
  created_at       datetime not null default current_timestamp,
  updated_at       datetime not null default current_timestamp on update current_timestamp,
  primary key (id),
  key idx_finance_tx_date (transaction_date),
  key idx_finance_tx_type (type),
  key idx_finance_tx_account (account_id),
  key idx_finance_tx_category (category_id),
  constraint fk_fin_tx_account  foreign key (account_id)  references finance_accounts  (id),
  constraint fk_fin_tx_category foreign key (category_id) references finance_categories (id),
  constraint fk_fin_tx_recorded foreign key (recorded_by_id) references members (id)
) engine=InnoDB default charset=utf8mb4;

create table if not exists finance_receipts (
  id              bigint not null auto_increment,
  receipt_no      varchar(50) not null,
  receipt_date    date not null,
  direction       varchar(10) not null,
  from_to         varchar(255),
  amount          decimal(14,2) not null,
  payment_method  varchar(20) default 'CASH',
  document_url    varchar(500),
  recorded_by_id  bigint not null,
  created_at      datetime not null default current_timestamp,
  primary key (id),
  unique key uk_receipt_no (receipt_no)
) engine=InnoDB default charset=utf8mb4;

create table if not exists finance_receipt_transactions (
  receipt_id      bigint not null,
  transaction_id  bigint not null,
  primary key (receipt_id, transaction_id),
  constraint fk_frt_receipt      foreign key (receipt_id)     references finance_receipts (id) on delete cascade,
  constraint fk_frt_transaction  foreign key (transaction_id) references finance_transactions (id) on delete cascade
) engine=InnoDB default charset=utf8mb4;

create table if not exists finance_report_snapshots (
  id               bigint not null auto_increment,
  report_type      varchar(30) not null,
  period_start     date not null,
  period_end       date not null,
  total_income     decimal(14,2) not null default 0.00,
  total_expense    decimal(14,2) not null default 0.00,
  net_balance      decimal(14,2) not null default 0.00,
  data             json,
  generated_by_id  bigint not null,
  generated_at     datetime not null default current_timestamp,
  export_format    varchar(10),
  primary key (id),
  key idx_report_period (period_start, period_end)
) engine=InnoDB default charset=utf8mb4;

-- seed
insert ignore into finance_categories (name, type, is_default) values
  ('Membership Fee','INCOME',true),('Donation','INCOME',true),('Interest','INCOME',true),
  ('Event Expense','EXPENSE',true),('Welfare Support','EXPENSE',true),
  ('Stationery','EXPENSE',true),('Travel','EXPENSE',true),('Other','EXPENSE',true);
insert ignore into finance_accounts (name, account_type) values
  ('Cash (Petty)','CASH'),('Committee Bank Account','BANK');

-- ============================================================================
-- PART E — STORED PROCEDURES (optional admin operations)
-- ============================================================================

-- Soft-remove a member (keeps all history; blocks login by flag).
drop procedure if exists remove_member;
delimiter $$
create procedure remove_member(
  p_member_id bigint,
  p_removed_by bigint,
  p_reason varchar(500)
)
begin
  update members
     set is_active = false,
         removed_at = current_timestamp,
         removed_by_id = p_removed_by,
         removed_reason = p_reason
   where id = p_member_id;
end$$
delimiter ;

-- Restore a soft-removed member.
drop procedure if exists restore_member;
delimiter $$
create procedure restore_member(p_member_id bigint)
begin
  update members
     set is_active = true,
         removed_at = null,
         removed_by_id = null,
         removed_reason = null
   where id = p_member_id;
end$$
delimiter ;
