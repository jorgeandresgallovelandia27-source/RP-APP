CREATE USER IF NOT EXISTS 'administrador'@'localhost' IDENTIFIED BY '1234';
GRANT ALL PRIVILEGES ON royal_prestige_db.* TO 'administrador'@'localhost';
FLUSH PRIVILEGES;
