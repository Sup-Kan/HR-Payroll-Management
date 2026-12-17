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
