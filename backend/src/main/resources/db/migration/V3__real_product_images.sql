-- Thay ảnh loremflickr (ngẫu nhiên, không liên quan sản phẩm) bằng ảnh thật từ CDN
-- của Bách Hóa Xanh / Điện Máy Xanh — cùng nguồn với 42 sản phẩm đã có ảnh chuẩn.
-- Guard WHERE ... LIKE '%loremflickr%' để không đè ảnh do quản trị viên tự upload sau này.

UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/9/image/production/2026/9/image/Products/2443/76451/nuoc-ngot-coca-cola-320ml_202609141622403630.jpg' WHERE id=2 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/8/image/production/2026/8/image/Products/2943/79310/sdn-fami-canxi-bich-200ml_202608211313154839.jpg' WHERE id=6 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/9/image/production/2026/9/image/Products/3359/79832/cosy-que-chocolate-132g_202609050943574830.jpg' WHERE id=7 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/9/image/production/2026/9/image/Products/3364/198852/snack-bap-ngot-oishi-vi-pho-mai-42g_202609062315310454.jpg' WHERE id=8 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/9/image/production/2026/9/image/Products/7199/160993/keo-deo-goldbears-haribo-goi-80g_202609062256138883.jpg' WHERE id=10 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/11/image/production/2026/11/image/Products/2804/85200/duong-tui-bien-hoa-pure-1kg-x-20_202611181604575198.jpg' WHERE id=13 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/10/image/production/2026/10/image/Products/2803/210392/muoi-tinh-say-bo-sung-i-ot-sosalco-goi-1kg_202610291441441591.jpg' WHERE id=14 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/10/image/production/2026/10/image/Products/2806/77241/hat-nem-knorr-tt-xo-900g_202610140957413127.jpg' WHERE id=15 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/8/image/production/2026/8/image/Products/2386/79312/sttt-vinamilk-dan-bo-cd-1l_202608211000497770.jpg' WHERE id=20 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/9/image/production/2026/9/image/Products/4929/331077/bo-10-hop-thuc-pham-nhua-pp-chu-nhat-kokusai-1000ml_202609301419092800.jpg' WHERE id=23 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdnv2.tgdd.vn/bhx-static/bhx/production/2026/9/image/production/2026/9/image/Products/2403/312399/chao-nhom-chong-dinh-2-quai-day-bang-rainy-14li-22-rnc2213tt-22cm_202609301419061407.jpg' WHERE id=24 AND thumbnail_url LIKE '%loremflickr%';
UPDATE products SET thumbnail_url='https://cdn.tgdd.vn/Products/Images/5205/300490/binh-giu-nhiet-inox-800ml-delites-z85-090123-110534-600x600.jpg' WHERE id=25 AND thumbnail_url LIKE '%loremflickr%';

-- Ảnh danh mục: dùng ảnh của một sản phẩm tiêu biểu ngay trong danh mục đó.
UPDATE categories c SET image_url = (
  SELECT p.thumbnail_url FROM products p
  WHERE p.category_id = c.id AND p.thumbnail_url LIKE '%tgdd.vn%'
  ORDER BY p.is_featured DESC, p.id LIMIT 1)
WHERE c.image_url LIKE '%loremflickr%'
  AND EXISTS (SELECT 1 FROM products p WHERE p.category_id = c.id AND p.thumbnail_url LIKE '%tgdd.vn%');
