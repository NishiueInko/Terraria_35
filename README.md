# Strata Sandbox

Strata Sandbox là game 2D chơi đơn bằng Java, lấy bối cảnh một vùng cao nguyên dưới ánh trăng. Người chơi điều khiển thợ khảo sát, đào các lớp địa chất và đặt lại vật liệu để mở đường.

## Phần A — Đặc tả phiên bản hiện tại

### 1. Cấu trúc và cách chạy

| Vị trí | Trách nhiệm |
| --- | --- |
| `pom.xml` | Maven, Java release 17, UTF-8, điểm vào `core.Main`. |
| `core/Main.java`, `core/GameEngine.java` | Cửa sổ Swing, Canvas AWT, ba bộ đệm, cập nhật vật lý và xử lý tương tác. |
| `world/World.java` | Mảng ô, sinh địa hình, truy vấn, đào và đặt. |
| `world/block/{Block,AirBlock,GrassBlock,DirtBlock,StoneBlock}.java` | Lớp trừu tượng và bốn đối tượng Flyweight đa hình. |
| `world/entity/{Entity,Player}.java` | Hitbox, trọng lực, va chạm, điều khiển và hoạt ảnh. |
| `client/{AssetManager,AudioManager,Camera,InputHandler,WorldRenderer}.java` | Tài nguyên tạo sẵn, âm thanh, camera, nhập liệu và hiển thị. |

Mã nguồn Java nằm trong `src/main/java`. Dự án dùng API đồ họa và âm thanh của JDK. Cần phiên đồ họa để mở game.

```powershell
mvn test-compile
mvn compile exec:java
```

Có thể biên dịch và chạy trực tiếp bằng JDK trong PowerShell.

```powershell
$source = Get-ChildItem src/main/java -Recurse -Filter '*.java' | ForEach-Object FullName
javac --release 17 -encoding UTF-8 -d target/classes @source
java -cp target/classes core.Main
```

### 2. Thế giới và khối

Lưới có 400 × 150 ô, mỗi ô 32 × 32 px, tương ứng 12.800 × 4.800 px. Bản đồ lưu 60.000 mã byte trong một mảng phẳng theo chỉ số `y * 400 + x`. Địa hình sinh theo ba sóng sin cố định. Mặt cỏ nằm trong phạm vi hàng 45–72, bên dưới có 4–7 ô đất và đá kéo dài tới đáy. Người chơi xuất hiện trên cỏ ở cột 200. Phiên chơi và mọi thay đổi trên bản đồ nằm trong bộ nhớ.

| Mã | Khối | Tính rắn | Có thể đào | Phím chọn |
| --- | --- | --- | --- | --- |
| 0 | Không khí | Không | Không | |
| 1 | Cỏ | Có | Có | 1 |
| 2 | Đất | Có | Có | 2 |
| 3 | Đá | Có | Có | 3 |

Bảng Flyweight dùng một đối tượng cho mỗi mã. Ngoài biên được coi là rắn khi tính va chạm và mặt tiếp giáp. Ba vật liệu có 16 ảnh biến thể được tạo trước. Mask 4 bit dùng các giá trị 1, 2, 4, 8 ứng với trên, phải, dưới và trái.

### 3. Điều khiển và tương tác

| Phím hoặc nút | Thao tác |
| --- | --- |
| A hoặc ← | Đi trái. |
| D hoặc → | Đi phải. |
| Space, W hoặc ↑ | Nhảy khi chạm đất. Giữ phím để nhảy lại khi tiếp đất. |
| 1, 2, 3 | Chọn cỏ, đất hoặc đá. Cỏ là lựa chọn mặc định. |
| Chuột trái | Nhấn hoặc giữ để đào khối có thể phá. |
| Chuột phải | Nhấn hoặc giữ để đặt loại khối đã chọn. |

Con trỏ được quy đổi sang lưới theo vị trí camera. Tầm tương tác là 5,5 ô (176 px), đo từ tâm hitbox đến tâm ô. Khi ô hợp lệ và trong tầm, bốn góc sáng đánh dấu vị trí. Đặt khối cần ô trống, ít nhất một khối tựa rắn trong bốn ô kề và không chồng lên hitbox người chơi. Chuột trái được ưu tiên nếu cả hai nút cùng hoạt động. Một thao tác thành công kích hoạt chu kỳ vung tay 12 tick nếu chu kỳ trước đã kết thúc.

### 4. Vật lý và camera

Hitbox người chơi rộng 24 px và cao 44 px. Tốc độ ngang là 4 px/tick, lực nhảy ban đầu là 10,5 px/tick, trọng lực là 0,55 px/tick² và tốc độ rơi tối đa là 14 px/tick. Va chạm AABB giải theo trục ngang rồi trục dọc. Tốc độ mỗi trục thấp hơn một ô mỗi tick, nên có thể kiểm tra hàng hoặc cột ở mép di chuyển. Thực thể được kẹp trong biên thế giới.

Camera khởi đầu tại tâm người chơi và tiến 15% khoảng cách còn lại tới vị trí đích mỗi tick. Góc nhìn được kẹp để toàn bộ vùng vẽ luôn nằm trong bản đồ.

### 5. Đồ họa và HUD

Cửa sổ căn giữa màn hình với vùng vẽ cố định 1280 × 720 px. Bầu trời, trăng, núi, địa hình, bộ đồ khảo sát và khung chọn được tạo bằng mã khi khởi động. Núi lặp ngang và dịch theo 20% hoành độ camera. Nearest neighbor giữ cạnh ảnh sắc khi phóng to. Bộ vẽ chỉ duyệt ô giao vùng nhìn, tối đa 41 × 24 ô.

Sprite 40 × 56 px được căn giữa theo đáy hitbox. Bộ ảnh ghép sẵn gồm 20 khung cơ bản và 4 khung vung tay. Khi chơi, khung 0 dùng cho đứng, khung 5 cho nhảy hoặc rơi và khung 6–19 cho bước đi. Sprite gốc hướng phải và được lật ngang khi hướng trái. HUD trên trái có ba ô hiển thị ảnh khối, số phím và viền sáng ở ô được chọn.

### 6. Âm thanh và hiệu năng

Một luồng daemon tạo và phát lặp đoạn nhạc nền tám nốt bằng Java Sound. Đóng cửa sổ yêu cầu dừng luồng âm thanh. Game tiếp tục chạy nếu hệ thống không cung cấp mixer tương thích. Game tự tạo toàn bộ hình ảnh và âm nhạc.

Vòng lặp dùng `System.nanoTime()`, cập nhật cố định 60 UPS và nhắm 60 FPS. Khi dư thời gian, luồng ngủ hoặc chờ ngắn. Game chạy bù tối đa năm bước để tránh dồn tải sau khi ngừng lâu. Tiêu đề cập nhật mỗi giây với số FPS và UPS đo được. Màu, phông, hình ảnh và mảng trạng thái được tạo ngoài vòng lặp. Mã gameplay và renderer không tạo đối tượng trực tiếp mỗi tick hoặc frame. AWT quản lý và có thể cấp phát đối tượng `Graphics2D` cho từng lượt vẽ. Vòng lặp luôn giải phóng lượt vẽ sau khi sử dụng.

