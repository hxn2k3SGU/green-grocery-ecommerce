-- Users
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    full_name     VARCHAR(150)  NOT NULL,
    email         VARCHAR(150)  NOT NULL UNIQUE,
    password_hash VARCHAR(255)  NOT NULL,
    phone         VARCHAR(20),
    role          VARCHAR(20)   NOT NULL DEFAULT 'CUSTOMER' CHECK (role IN ('CUSTOMER', 'ADMIN')),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- Categories (self-referencing for optional 1-level sub-categories)
CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    slug        VARCHAR(160) NOT NULL UNIQUE,
    description TEXT,
    image_url   VARCHAR(500),
    parent_id   BIGINT REFERENCES categories (id) ON DELETE SET NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_categories_parent_id ON categories (parent_id);

-- Products
CREATE TABLE products (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(200)   NOT NULL,
    slug           VARCHAR(220)   NOT NULL UNIQUE,
    description    TEXT,
    price          NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    sale_price     NUMERIC(12, 2) CHECK (sale_price >= 0),
    sku            VARCHAR(50)    UNIQUE,
    stock_quantity INT            NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    unit           VARCHAR(30)    NOT NULL DEFAULT 'sản phẩm',
    category_id    BIGINT         NOT NULL REFERENCES categories (id) ON DELETE RESTRICT,
    thumbnail_url  VARCHAR(500),
    is_featured    BOOLEAN        NOT NULL DEFAULT false,
    is_active      BOOLEAN        NOT NULL DEFAULT true,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX idx_products_category_id ON products (category_id);
CREATE INDEX idx_products_is_featured ON products (is_featured) WHERE is_featured = true;
CREATE INDEX idx_products_is_active ON products (is_active) WHERE is_active = true;

-- Product images (gallery, beyond the single thumbnail)
CREATE TABLE product_images (
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT       NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    image_url  VARCHAR(500) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0
);

CREATE INDEX idx_product_images_product_id ON product_images (product_id);

-- Orders
CREATE TABLE orders (
    id               BIGSERIAL PRIMARY KEY,
    order_code       VARCHAR(30)    NOT NULL UNIQUE,
    user_id          BIGINT         NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'PROCESSING', 'SHIPPING', 'COMPLETED', 'CANCELLED')),
    payment_method   VARCHAR(20)    NOT NULL CHECK (payment_method IN ('COD', 'VNPAY')),
    payment_status   VARCHAR(20)    NOT NULL DEFAULT 'UNPAID'
        CHECK (payment_status IN ('UNPAID', 'PAID', 'FAILED')),
    subtotal         NUMERIC(12, 2) NOT NULL CHECK (subtotal >= 0),
    shipping_fee     NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (shipping_fee >= 0),
    total            NUMERIC(12, 2) NOT NULL CHECK (total >= 0),
    shipping_name    VARCHAR(150)   NOT NULL,
    shipping_phone   VARCHAR(20)    NOT NULL,
    shipping_address VARCHAR(500)   NOT NULL,
    note             VARCHAR(500),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX idx_orders_user_id ON orders (user_id);
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_order_code ON orders (order_code);

-- Order items (snapshot of product name/price at time of purchase)
CREATE TABLE order_items (
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT         NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id   BIGINT         REFERENCES products (id) ON DELETE SET NULL,
    product_name VARCHAR(200)   NOT NULL,
    unit_price   NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
    quantity     INT            NOT NULL CHECK (quantity > 0),
    line_total   NUMERIC(12, 2) NOT NULL CHECK (line_total >= 0)
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);
