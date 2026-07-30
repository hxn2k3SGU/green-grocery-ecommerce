-- Categories
INSERT INTO categories (name, slug, description, image_url, sort_order) VALUES
    ('Đồ uống', 'do-uong', 'Nước ngọt, nước suối, bia, cà phê, trà', 'https://loremflickr.com/400/300/beverages,drinks?lock=1', 1),
    ('Bánh kẹo', 'banh-keo', 'Bánh quy, kẹo, snack, socola', 'https://loremflickr.com/400/300/candy,snacks?lock=2', 2),
    ('Gia vị', 'gia-vi', 'Nước mắm, muối, đường, dầu ăn, gia vị nêm nếm', 'https://loremflickr.com/400/300/spices,seasoning?lock=3', 3),
    ('Thực phẩm khô', 'thuc-pham-kho', 'Mì gói, gạo, bún khô, đồ hộp', 'https://loremflickr.com/400/300/pantry,noodles?lock=4', 4),
    ('Sữa & sản phẩm từ sữa', 'sua-va-san-pham-tu-sua', 'Sữa tươi, sữa chua, sữa bột, phô mai', 'https://loremflickr.com/400/300/milk,dairy?lock=5', 5),
    ('Đồ gia dụng', 'do-gia-dung', 'Dụng cụ nhà bếp, đồ dùng gia đình', 'https://loremflickr.com/400/300/kitchenware,household?lock=6', 6),
    ('Chăm sóc cá nhân', 'cham-soc-ca-nhan', 'Dầu gội, sữa tắm, kem đánh răng', 'https://loremflickr.com/400/300/cosmetics,toiletries?lock=7', 7),
    ('Vệ sinh nhà cửa', 've-sinh-nha-cua', 'Nước rửa chén, bột giặt, nước lau sàn', 'https://loremflickr.com/400/300/cleaning,detergent?lock=8', 8);

-- Products: Đồ uống (category_id 1)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Nước suối Aquafina 500ml', 'nuoc-suoi-aquafina-500ml', 'Nước uống tinh khiết đóng chai 500ml.', 6000, NULL, 'DU-001', 200, 'chai', 1, 'https://loremflickr.com/600/600/mineralwater,bottle?lock=9', true, true),
    ('Coca-Cola lon 330ml', 'coca-cola-lon-330ml', 'Nước ngọt có gas Coca-Cola lon 330ml.', 10000, 9000, 'DU-002', 150, 'lon', 1, 'https://loremflickr.com/600/600/cola,can?lock=10', true, true),
    ('Cà phê sữa đá G7 hòa tan (hộp 15 gói)', 'ca-phe-sua-da-g7-hop-15-goi', 'Cà phê hòa tan 3 trong 1, hộp 15 gói x 16g.', 45000, NULL, 'DU-003', 80, 'hộp', 1, 'https://loremflickr.com/600/600/instantcoffee?lock=11', false, true),
    ('Trà xanh không độ 500ml', 'tra-xanh-khong-do-500ml', 'Trà xanh đóng chai giải nhiệt.', 10000, NULL, 'DU-004', 120, 'chai', 1, 'https://loremflickr.com/600/600/greentea,bottle?lock=12', false, true),
    ('Bia Heineken lon 330ml', 'bia-heineken-lon-330ml', 'Bia Heineken nhập khẩu, lon 330ml.', 22000, NULL, 'DU-005', 100, 'lon', 1, 'https://loremflickr.com/600/600/beer,can?lock=13', false, true),
    ('Sữa đậu nành Fami 200ml', 'sua-dau-nanh-fami-200ml', 'Sữa đậu nành tiệt trùng Fami.', 7000, NULL, 'DU-006', 180, 'hộp', 1, 'https://loremflickr.com/600/600/soybeans,drink?lock=40', false, true);

-- Products: Bánh kẹo (category_id 2)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Bánh Cosy quy bơ 200g', 'banh-cosy-quy-bo-200g', 'Bánh quy bơ giòn thơm, hộp 200g.', 32000, NULL, 'BK-001', 90, 'hộp', 2, 'https://loremflickr.com/600/600/buttercookies?lock=15', true, true),
    ('Snack Oishi khoai tây 40g', 'snack-oishi-khoai-tay-40g', 'Snack khoai tây chiên giòn vị tự nhiên.', 8000, NULL, 'BK-002', 200, 'gói', 2, 'https://loremflickr.com/600/600/potatochips?lock=16', false, true),
    ('Socola KitKat 4 thanh', 'socola-kitkat-4-thanh', 'Bánh xốp phủ socola KitKat.', 25000, 22000, 'BK-003', 70, 'gói', 2, 'https://loremflickr.com/600/600/chocolate,candybar?lock=17', true, true),
    ('Kẹo dẻo Haribo 100g', 'keo-deo-haribo-100g', 'Kẹo dẻo trái cây Haribo nhập khẩu.', 35000, NULL, 'BK-004', 60, 'gói', 2, 'https://loremflickr.com/600/600/gummycandy?lock=18', false, true);

-- Products: Gia vị (category_id 3)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Nước mắm Nam Ngư 500ml', 'nuoc-mam-nam-ngu-500ml', 'Nước mắm truyền thống đậm đà.', 35000, NULL, 'GV-001', 150, 'chai', 3, 'https://loremflickr.com/600/600/fishsauce,bottle?lock=19', true, true),
    ('Dầu ăn Neptune 1L', 'dau-an-neptune-1l', 'Dầu thực vật cao cấp Neptune.', 52000, 48000, 'GV-002', 100, 'chai', 3, 'https://loremflickr.com/600/600/cookingoil,bottle?lock=20', true, true),
    ('Đường tinh luyện Biên Hòa 1kg', 'duong-tinh-luyen-bien-hoa-1kg', 'Đường trắng tinh luyện, gói 1kg.', 25000, NULL, 'GV-003', 130, 'gói', 3, 'https://loremflickr.com/600/600/sugarcubes?lock=41', false, true),
    ('Muối i-ốt tinh khiết 500g', 'muoi-i-ot-tinh-khiet-500g', 'Muối tinh i-ốt cho bữa ăn hằng ngày.', 8000, NULL, 'GV-004', 200, 'gói', 3, 'https://loremflickr.com/600/600/saltshaker?lock=51', false, true),
    ('Hạt nêm Knorr 900g', 'hat-nem-knorr-900g', 'Hạt nêm từ thịt và xương ống.', 65000, NULL, 'GV-005', 90, 'gói', 3, 'https://loremflickr.com/600/600/seasoning,powder?lock=23', false, true);

-- Products: Thực phẩm khô (category_id 4)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Mì Hảo Hảo tôm chua cay (thùng 30 gói)', 'mi-hao-hao-tom-chua-cay-thung-30-goi', 'Mì ăn liền Hảo Hảo vị tôm chua cay.', 120000, 110000, 'TK-001', 60, 'thùng', 4, 'https://loremflickr.com/600/600/ramennoodles?lock=43', true, true),
    ('Gạo ST25 túi 5kg', 'gao-st25-tui-5kg', 'Gạo thơm ST25 đặc sản, túi 5kg.', 165000, NULL, 'TK-002', 50, 'túi', 4, 'https://loremflickr.com/600/600/rice,bag?lock=25', true, true),
    ('Cá hộp sốt cà Ba Cô Gái 155g', 'ca-hop-sot-ca-ba-co-gai-155g', 'Cá nục sốt cà chua đóng hộp.', 18000, NULL, 'TK-003', 110, 'hộp', 4, 'https://loremflickr.com/600/600/cannedfish?lock=26', false, true),
    ('Bún khô Safoco 400g', 'bun-kho-safoco-400g', 'Bún khô tiện lợi, gói 400g.', 15000, NULL, 'TK-004', 95, 'gói', 4, 'https://loremflickr.com/600/600/ricenoodles?lock=27', false, true);

-- Products: Sữa & sản phẩm từ sữa (category_id 5)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Sữa tươi Vinamilk 100% 1L', 'sua-tuoi-vinamilk-100-1l', 'Sữa tươi tiệt trùng không đường, hộp 1L.', 34000, NULL, 'SU-001', 140, 'hộp', 5, 'https://loremflickr.com/600/600/milk,carton?lock=28', true, true),
    ('Sữa chua ăn Vinamilk lốc 4 hộp', 'sua-chua-an-vinamilk-loc-4-hop', 'Sữa chua có đường, lốc 4 hộp x 100g.', 22000, NULL, 'SU-002', 120, 'lốc', 5, 'https://loremflickr.com/600/600/yoghurt?lock=52', false, true),
    ('Phô mai con bò cười hộp 8 miếng', 'pho-mai-con-bo-cuoi-hop-8-mieng', 'Phô mai tách kem, hộp 8 miếng.', 45000, 40000, 'SU-003', 70, 'hộp', 5, 'https://loremflickr.com/600/600/cheddar?lock=53', false, true);

-- Products: Đồ gia dụng (category_id 6)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Bộ 3 hộp nhựa đựng thực phẩm', 'bo-3-hop-nhua-dung-thuc-pham', 'Bộ hộp nhựa an toàn, nắp kín, 3 kích cỡ.', 89000, NULL, 'GD-001', 40, 'bộ', 6, 'https://loremflickr.com/600/600/lunchbox?lock=54', false, true),
    ('Chảo chống dính 24cm', 'chao-chong-dinh-24cm', 'Chảo chống dính đáy từ, dùng được bếp từ.', 175000, 155000, 'GD-002', 30, 'cái', 6, 'https://loremflickr.com/600/600/cookware?lock=55', true, true),
    ('Bình giữ nhiệt 500ml', 'binh-giu-nhiet-500ml', 'Bình giữ nhiệt inox 304, giữ nóng/lạnh 12h.', 129000, NULL, 'GD-003', 55, 'cái', 6, 'https://loremflickr.com/600/600/thermos,flask?lock=33', false, true);

-- Products: Chăm sóc cá nhân (category_id 7)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Dầu gội Clear bạc hà 650g', 'dau-goi-clear-bac-ha-650g', 'Dầu gội sạch gàu hương bạc hà the mát.', 98000, NULL, 'CS-001', 65, 'chai', 7, 'https://loremflickr.com/600/600/shampoo,bottle?lock=34', false, true),
    ('Sữa tắm Dove dưỡng ẩm 500g', 'sua-tam-dove-duong-am-500g', 'Sữa tắm dưỡng ẩm chiết xuất tự nhiên.', 105000, 95000, 'CS-002', 58, 'chai', 7, 'https://loremflickr.com/600/600/bodywash?lock=48', true, true),
    ('Kem đánh răng P/S bảo vệ 3 lần 200g', 'kem-danh-rang-ps-bao-ve-3-lan-200g', 'Kem đánh răng ngừa sâu răng, hơi thở thơm mát.', 32000, NULL, 'CS-003', 100, 'tuýp', 7, 'https://loremflickr.com/600/600/toothpaste?lock=36', false, true);

-- Products: Vệ sinh nhà cửa (category_id 8)
INSERT INTO products (name, slug, description, price, sale_price, sku, stock_quantity, unit, category_id, thumbnail_url, is_featured, is_active) VALUES
    ('Nước rửa chén Sunlight chanh 750g', 'nuoc-rua-chen-sunlight-chanh-750g', 'Nước rửa chén sạch dầu mỡ, hương chanh.', 28000, NULL, 'VS-001', 110, 'chai', 8, 'https://loremflickr.com/600/600/dishsoap,bottle?lock=37', false, true),
    ('Bột giặt Omo 3kg', 'bot-giat-omo-3kg', 'Bột giặt đánh bay vết bẩn cứng đầu.', 145000, 132000, 'VS-002', 75, 'túi', 8, 'https://loremflickr.com/600/600/washingpowder?lock=49', true, true),
    ('Nước lau sàn Gift bạc hà 1L', 'nuoc-lau-san-gift-bac-ha-1l', 'Nước lau sàn kháng khuẩn hương bạc hà.', 35000, NULL, 'VS-003', 85, 'chai', 8, 'https://loremflickr.com/600/600/mopbucket?lock=50', false, true);
