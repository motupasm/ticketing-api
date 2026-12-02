ALTER TABLE bookings DROP CHECK chk_bookings_status;

ALTER TABLE bookings ADD CONSTRAINT chk_bookings_status
    CHECK (status IN ("CONFIRMED" , "CANCELLED"));