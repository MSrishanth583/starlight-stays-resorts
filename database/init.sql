CREATE DATABASE IF NOT EXISTS starlight_user;
CREATE DATABASE IF NOT EXISTS starlight_room;
CREATE DATABASE IF NOT EXISTS starlight_property;
CREATE DATABASE IF NOT EXISTS starlight_booking;

GRANT ALL PRIVILEGES ON starlight_user.* TO 'starlight_app'@'%';
GRANT ALL PRIVILEGES ON starlight_room.* TO 'starlight_app'@'%';
GRANT ALL PRIVILEGES ON starlight_property.* TO 'starlight_app'@'%';
GRANT ALL PRIVILEGES ON starlight_booking.* TO 'starlight_app'@'%';

FLUSH PRIVILEGES;
