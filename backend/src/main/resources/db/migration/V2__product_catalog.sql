CREATE TABLE products (
    id UUID PRIMARY KEY,
    sku VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(800) NOT NULL,
    price NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    stock INTEGER NOT NULL CHECK (stock >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_products_active_name ON products (active, name);

INSERT INTO products (id, sku, name, description, price, stock) VALUES
    ('10000000-0000-0000-0000-000000000001', 'KEYBOARD-PRO', 'Orbit Mechanical Keyboard', 'Hot-swappable switches, quiet stabilizers and a compact 75% layout.', 38900.00, 18),
    ('10000000-0000-0000-0000-000000000002', 'MOUSE-AIR', 'Nimbus Wireless Mouse', 'Lightweight wireless mouse with silent clicks and USB-C charging.', 16900.00, 32),
    ('10000000-0000-0000-0000-000000000003', 'HEADSET-STUDIO', 'Echo Studio Headset', 'Comfortable closed-back headset with a detachable microphone.', 27900.00, 14),
    ('10000000-0000-0000-0000-000000000004', 'DESK-LAMP', 'Luma Desk Light', 'Dimmable desk light with warm and cool modes for late study sessions.', 14500.00, 21),
    ('10000000-0000-0000-0000-000000000005', 'SLEEVE-14', 'Field Laptop Sleeve', 'Water-resistant 14-inch sleeve made for everyday campus travel.', 8900.00, 40),
    ('10000000-0000-0000-0000-000000000006', 'HUB-7IN1', 'Dockside USB-C Hub', 'Seven-port USB-C hub with HDMI, card reader and power delivery.', 22900.00, 16);

UPDATE platform_metadata SET schema_version = '2.1.0' WHERE id = 1;

