# Terraria 35

Terraria 35 là game 2D chơi đơn bằng Java mang cốt lõi sinh tồn Terraria: có chu kỳ Ngày/Đêm, lớp địa hình khối và tường nền, hệ thống vật phẩm – công cụ – vũ khí đa hình gắn với hotbar 9 ô, cơ chế rơi & nhặt đồ, và sinh vật với 3 trạng thái hành vi.

## Phần A — Đặc tả phiên bản hiện tại

### 1. Cấu trúc và cách chạy

| Vị trí | Trách nhiệm |
| --- | --- |
| `pom.xml` | Maven, Java release 17, UTF-8, điểm vào `core.Main`, không phụ thuộc thư viện ngoài. |
| `core/{Main,GameEngine}.java` | Cửa sổ Swing, Canvas AWT, ba bộ đệm, vòng lặp 60 UPS/60 FPS và điều phối `Item.use(...)` đa hình. |
| `world/{World,Lootable}.java` | Lưới khối `400 × 150`, lưới tường nền, chu kỳ thời gian, Object Pool `DroppedItem[128]` & `Mob[24]` và hợp đồng rơi đồ. |
| `world/time/{TimePhase,DayPhase,NightPhase,WorldTime}.java` | Bộ đếm chu kỳ Ngày/Đêm `7.200` tick và hai pha thời gian đa hình. |
| `world/block/{Block,AirBlock,GrassBlock,DirtBlock,StoneBlock}.java` | Lớp trừu tượng `Block implements Lootable` và bốn Flyweight khối địa hình. |
| `world/wall/{Wall,AirWall,DirtWall,StoneWall}.java` | Lớp trừu tượng `Wall implements Lootable` và ba Flyweight tường nền. |
| `world/item/{Usable,Item,ToolItem,PickaxeItem,HammerItem,WeaponItem,SwordItem,PlaceableItem,BlockItem,WallItem,ConsumableItem,FoodItem}.java` | Hợp đồng `Usable` và phân cấp `Item` Flyweight cho công cụ, vũ khí, vật phẩm đặt lưới và tiêu hao. |
| `world/entity/{Entity,Damageable,LivingEntity,Player,DroppedItem,MobBehavior,PassiveBehavior,NeutralBehavior,HostileBehavior,Mob,BunnyMob,SlimeMob,ZombieMob}.java` | Hitbox, vật lý va chạm, chiến đấu, Hotbar 9 ô, vật phẩm rơi và 3 loài sinh vật theo 3 chiến lược AI tĩnh. |
| `client/{AssetManager,AudioManager,Camera,InputHandler,WorldRenderer}.java` | Tài nguyên tạo sẵn + bảng màu/chữ cache Zero-GC, âm thanh nền, camera, nhập liệu `1–9` và trình vẽ đa lớp. |

Mã nguồn Java nằm trong `src/main/java` và kiểm thử tự động (`java -ea`) nằm trong `src/test/java`. Dự án chỉ dùng API chuẩn của JDK.

```powershell
mvn test-compile
mvn compile exec:java
```

Có thể biên dịch và chạy trực tiếp bằng JDK trong PowerShell.

```powershell
$source = Get-ChildItem src/main/java -Recurse -Filter '*.java' | ForEach-Object FullName
& "$env:JAVA_HOME\bin\javac.exe" --release 17 -encoding UTF-8 -d target/classes $source
& "$env:JAVA_HOME\bin\java.exe" -cp target/classes core.Main
```

### 2. Thế giới, khối, tường nền và chu kỳ Ngày/Đêm

Lưới có 400 × 150 ô, mỗi ô 32 × 32 px (12.800 × 4.800 px), lưu trong hai mảng phẳng 60.000 byte (`tiles` cho khối tiền cảnh và `walls` cho tường nền). Địa hình sinh theo ba sóng sin cố định: mặt cỏ ở hàng 45–72, bên dưới có 4–7 ô đất (kèm `DirtWall`) và đá (kèm `StoneWall`) kéo dài tới đáy; từ mặt cỏ trở lên là `AirWall`. Ngoài biên thế giới là đá và tường đá bên dưới mặt đất.

| Mã | Khối (`Block`) | Rắn | Phá được | Sức đào tối thiểu | Vật phẩm rơi |
| --- | --- | --- | --- | --- | --- |
| 0 | Không khí (`AirBlock`) | Không | Không | 0 | Không |
| 1 | Cỏ (`GrassBlock`) | Có | Có | 5 | `ITEM_GRASS` (1) |
| 2 | Đất (`DirtBlock`) | Có | Có | 5 | `ITEM_DIRT` (1) |
| 3 | Đá (`StoneBlock`) | Có | Có | 8 | `ITEM_STONE` (1) |

| Mã | Tường nền (`Wall`) | Hiển thị | Phá được | Sức búa tối thiểu | Vật phẩm rơi |
| --- | --- | --- | --- | --- | --- |
| 0 | Tường rỗng (`AirWall`) | Không | Không | 0 | Không |
| 1 | Tường đất (`DirtWall`) | Có | Có | 5 | `ITEM_DIRT_WALL` (1) |
| 2 | Tường đá (`StoneWall`) | Có | Có | 8 | `ITEM_STONE_WALL` (1) |

- **Chu kỳ Ngày/Đêm (`WorldTime`):** Dài `7.200` tick (2 phút ở 60 UPS). Tick `0..4.319` là pha `Ngày` (`DayPhase`: sinh 55% Thỏ, 45% Slime), tick `4.320..7.199` là pha `Đêm` (`NightPhase`: sinh 65% Zombie, 35% Slime). Hoàng hôn (`3.720..4.319`) và bình minh (`6.600..7.199`) chuyển mượt qua 17 bậc bầu trời (`0..16`) và 13 bậc bóng tối (`0..12`).

### 3. Vật phẩm, Hotbar 9 ô và Điều khiển

Người chơi sở hữu Hotbar 9 ô (trần xếp chồng `999`/ô), khởi đầu có sẵn `1: Cuốc`, `2: Búa`, `3: Kiếm` (dùng không hao); các ô `4–9` trống để chứa vật phẩm nhặt được.

| Mã | Vật phẩm (`Item`) | Nhóm | Nhịp dùng (tick) | Hành vi chính |
| --- | --- | --- | --- | --- |
| 1 | Cuốc (`PickaxeItem`) | `ToolItem` | 10 | Đào khối rắn trong tầm 5,5 ô (sức mạnh 10). |
| 2 | Búa (`HammerItem`) | `ToolItem` | 10 | Đập tường nền lộ sáng (`!isSolid`) trong tầm 5,5 ô (sức mạnh 10). |
| 3 | Kiếm (`SwordItem`) | `WeaponItem` | 14 | Quét hộp `44 × 48 px` trước mặt gây 15 sát thương và đẩy lùi (không giới hạn tầm ô). |
| 4–6 | Khối Cỏ/Đất/Đá (`BlockItem`) | `PlaceableItem` | 6 | Đặt khối vào ô trống có điểm tựa (4 khối kề hoặc tường nền), không đè Player/Mob sống; trừ 1 đơn vị. |
| 7–8 | Tường Đất/Đá (`WallItem`) | `PlaceableItem` | 5 | Đặt tường nền vào ô thoáng (`!isSolid`) còn trống có điểm tựa kề; trừ 1 đơn vị. |
| 9 | Thức ăn (`FoodItem`) | `ConsumableItem` | 18 | Hồi 20 HP khi người chơi đang thiếu máu; trừ 1 đơn vị. |

| Phím hoặc nút | Thao tác |
| --- | --- |
| A hoặc ← | Đi trái. |
| D hoặc → | Đi phải. |
| Space, W hoặc ↑ | Nhảy khi chạm đất. Giữ phím để nhảy lại khi tiếp đất. |
| 1–9 | Chọn ô Hotbar tương ứng (0..8). |
| Chuột trái | Nhấn hoặc giữ để kích hoạt đa hình `Item.use(...)` của vật phẩm đang cầm. |

Khung chọn vàng chỉ hiển thị khi ô con trỏ hợp lệ trong tầm 5,5 ô (176 px) và vật phẩm đang cầm tương tác với ô lưới (`targetsTile() == true`). Khi dùng vũ khí hoặc vật phẩm không nhắm ô, hướng mặt người chơi tự quay theo vị trí con trỏ.

### 4. Thực thể sống, Vật phẩm rơi và Sinh vật (Mob)

- **Vật lý & Camera:** Hitbox người chơi `24 × 44 px`, tốc độ ngang `4 px/tick`, lực nhảy `10,5 px/tick`, trọng lực `0,55 px/tick²`, tốc độ rơi tối đa `14 px/tick`. Va chạm AABB giải theo trục ngang rồi dọc. Camera nội suy 15% mỗi tick và kẹp trong bản đồ.
- **Chiến đấu & Hồi sinh:** `LivingEntity` quản lý máu, miễn thương `20` tick và khóa đẩy lùi `8` tick. Người chơi có `100 HP`; khi máu về `0`, tự hồi sinh đầy máu tại điểm xuất phát cột giữa bản đồ với `60` tick miễn thương và giữ nguyên Hotbar.
- **Vật phẩm rơi (`DroppedItem`):** Pool cố định `128` phần tử (`14 × 14 px`), trễ nhặt `12` tick, tự gộp cụm cùng loại trong bán kính `28 px`, tự hút về người chơi trong bán kính `56 px` khi Hotbar còn chỗ; nếu đầy pool sẽ tái sử dụng cụm có tuổi thọ lớn nhất.
- **Sinh vật (`Mob`):** Pool cố định `24` bản thể (`8 BunnyMob`, `8 SlimeMob`, `8 ZombieMob`), tối đa `12` con hoạt động đồng thời; sinh mỗi `150` tick ở khoảng cách `24..42` ô ngang và tự thu hồi khi cách quá `65` ô.
  - `BunnyMob` (`PassiveBehavior`): `20 HP`, vô hại, chạy trốn gấp đôi tốc độ trong `180` tick khi bị đánh, rơi `1 FoodItem`.
  - `SlimeMob` (`NeutralBehavior`): `35 HP`, vô hại khi chưa bị đánh; sau khi bị đánh bật khiêu khích `360` tick, nhảy đuổi theo người chơi và gây `8` sát thương chạm, rơi `1 FoodItem`.
  - `ZombieMob` (`HostileBehavior`): `50 HP`, chỉ sinh ban đêm, chủ động đuổi theo trong bán kính `16` ô, nhảy vượt bậc 1 ô, gây `12` sát thương chạm, rơi `2 FoodItem`.

### 5. Đồ họa và HUD

Cửa sổ căn giữa màn hình với vùng vẽ cố định `1280 × 720 px`, phóng ảnh theo nearest-neighbor. Toàn bộ bầu trời ngày/đêm, núi parallax (20% hoành độ camera), 16 biến thể mỗi loại khối, họa tiết tường nền, 9 biểu tượng vật phẩm `24 × 24 px`, sprite 2 khung cho 3 loài Mob và bộ 24 khung nhân vật được tạo sẵn lúc khởi động. Trình vẽ chỉ duyệt ô giao vùng nhìn (tối đa `41 × 24` ô), bỏ qua vẽ tường bị khối rắn che khuất, sau đó vẽ vật phẩm rơi, Mob (kèm thanh máu khi bị thương), người chơi, khung chọn vàng, lớp phủ bóng tối ban đêm và HUD góc trên trái gồm 9 ô Hotbar (số phím, biểu tượng, số lượng), thanh HP và nhãn `Ngày`/`Đêm`.

### 6. Âm thanh và hiệu năng

Một luồng daemon phát lặp đoạn nhạc nền tám nốt bằng Java Sound và tự dừng khi đóng cửa sổ (game vẫn chạy bình thường nếu thiếu mixer tương thích). Vòng lặp dùng `System.nanoTime()` giữ ổn định `60 UPS` và `60 FPS`, chạy bù tối đa 5 bước, cập nhật FPS/UPS lên tiêu đề cửa sổ mỗi giây. Mọi bảng màu, `AlphaComposite`, phông chữ, chuỗi số `"0".."999"`, đối tượng Flyweight và Object Pool đều khởi tạo ngoài vòng lặp để đạt Zero-GC tuyệt đối trong `update()` và `render()`.
