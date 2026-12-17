-- Migration v10: email nhân viên và thông báo nội bộ.
-- Chạy một lần trên CẢ hr_payroll_primary và hr_payroll_sandbox.
USE hr_payroll_primary;
ALTER TABLE employees ADD COLUMN email VARCHAR(190) NULL AFTER full_name;
UPDATE employees SET email=CONCAT(LOWER(employee_code), '@hrpayroll.local') WHERE email IS NULL;
CREATE UNIQUE INDEX uq_employees_email ON employees(email);
-- Thông báo nội bộ: mỗi bản ghi gửi từ một nhân viên tới một nhân viên.
CREATE TABLE notifications (
    notification_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    sender_employee_id INT UNSIGNED NOT NULL,
    recipient_employee_id INT UNSIGNED NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message_body TEXT NOT NULL,
    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at DATETIME NULL,
    CONSTRAINT fk_notifications_sender FOREIGN KEY (sender_employee_id) REFERENCES employees(employee_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_employee_id) REFERENCES employees(employee_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_notifications_recipient_date (recipient_employee_id, sent_at),
    INDEX idx_notifications_sender_date (sender_employee_id, sent_at)
) ENGINE=InnoDB;

USE hr_payroll_sandbox;
ALTER TABLE employees ADD COLUMN email VARCHAR(190) NULL AFTER full_name;
UPDATE employees SET email=CONCAT(LOWER(employee_code), '@hrpayroll.local') WHERE email IS NULL;
CREATE UNIQUE INDEX uq_employees_email ON employees(email);
-- Thông báo nội bộ: mỗi bản ghi gửi từ một nhân viên tới một nhân viên.
CREATE TABLE notifications (
    notification_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    sender_employee_id INT UNSIGNED NOT NULL,
    recipient_employee_id INT UNSIGNED NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message_body TEXT NOT NULL,
    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at DATETIME NULL,
    CONSTRAINT fk_notifications_sender FOREIGN KEY (sender_employee_id) REFERENCES employees(employee_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_employee_id) REFERENCES employees(employee_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_notifications_recipient_date (recipient_employee_id, sent_at),
    INDEX idx_notifications_sender_date (sender_employee_id, sent_at)
) ENGINE=InnoDB;
