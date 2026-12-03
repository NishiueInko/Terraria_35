# Terraria 35

Terraria 35 là game sinh tồn 2D chơi đơn viết bằng Java. Thế giới gồm Rừng, Tuyết và Sa mạc, có hang động, quặng phân tầng, chu kỳ Ngày/Đêm, 48 công thức, 10 loài quái thường và 3 boss.

- **Wave 1** bổ sung 3 ô phụ kiện, giày tăng tốc, nhảy thêm trên không và móc kéo (`F`), cùng vết nứt khi đào, hiệu ứng hạt, số sát thương, rung camera và SFX chiến đấu.
- **Wave 2** bổ sung cây tuyết, xương rồng, vật liệu và tường nền riêng cho từng biome. Ice Slime, Spiked Ice Slime và Sand Slime xuất hiện theo vùng. Nhạc WAV đổi theo menu, boss, biome và Ngày/Đêm.

## Phần A — Đặc tả phiên bản hiện tại

### 1. Cấu trúc và cách chạy

| Vị trí | Trách nhiệm |
| --- | --- |
| `core/{Main,GameEngine}.java` | Cửa sổ Swing, Canvas AWT, ba bộ đệm, vòng lặp 60 UPS/60 FPS, ngắm bắn 360°, điều phối đa hình `Item.use(...)`, `Interactable.interact(...)`, kéo/thả Túi–Giáp–Rương và cuộn bảng Crafting. |
| `world/{World,WorldGenerator,SaveManager,LightMap,ItemContainer,Inventory,ChestStorage,Lootable}.java` | Lưới khối và tường `400 × 150`, sinh địa hình theo seed, lưu GZIP, Fog of War, ánh sáng BFS, túi 36 ô cùng 3 ô giáp và 3 ô phụ kiện, 16 rương, pool 128 vật phẩm rơi, 60 mob thường, 128 viên đạn và 3 boss tái sử dụng. |
| `world/time/{TimePhase,DayPhase,NightPhase,WorldTime}.java` | Bộ đếm chu kỳ Ngày/Đêm `7.200` tick và hai pha thời gian đa hình. |
| `world/block/`, `world/wall/` | Flyweight cho khối (`0..25`) và tường nền (`0..6`). |
| `world/item/`, `world/crafting/` | 74 vật phẩm và 48 công thức chế tạo bằng tay hoặc tại bàn chế tạo. |
| `world/entity/` | Hitbox, chuyển động, chiến đấu, hành vi mob và boss, vật phẩm rơi và đạn dùng pool. |
| `client/` | Nạp sprite từ `CalamityTexturePack/Content/Images/` và `Terraria/`, vẽ HUD và minimap, xử lý input, phát nhạc WAV và SFX. |

Mã nguồn Java nằm trong `src/main/java` và kiểm thử tự động (`java -ea`) nằm trong `src/test/java`. Dự án chỉ dùng API chuẩn của JDK (Java 17+, UTF-8).

```powershell
$source = Get-ChildItem src/main/java -Recurse -Filter '*.java' | ForEach-Object FullName
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -d target/classes $source
& "$env:JAVA_HOME\bin\java.exe" -cp target/classes core.Main
```

Trên Windows, tạo sáu track tại `audio/music/` từ các MP3 đi kèm bằng `pwsh -NoProfile -File scripts/convert-music.ps1`. Các WAV được tạo cục bộ. Game dùng nhạc PCM tổng hợp nếu thiếu tệp WAV hoặc định dạng tệp không đọc được.

### 2. Thế giới, khối, tường nền, ánh sáng và chu kỳ Ngày/Đêm

Lưới có `400 × 150` ô, mỗi ô `32 × 32 px` (`12.800 × 4.800 px`), lưu trong hai mảng phẳng `60.000` byte (`tiles` và `walls`). `WorldGenerator` sinh thế giới theo hạt giống `rngSeed` (`xorshift64`, mặc định xác định khi khởi tạo `new World()`):
- **Tạo thế giới mới (`World.regenerate()`):** Chọn `rngSeed` mới khác hạt giống cũ, xóa trắng toàn bộ lưới khối (`AirBlock`), tường nền (`AirWall`), sương mù (`explored`), rương, thời gian và thực thể tạm rồi sinh lại hoàn toàn địa hình bề mặt (`surfaceY`), hang động, cửa hang, quặng và cây gỗ; đồng thời đặt lại nhân vật mới (`Player.resetNewPlayer`) sạch túi đồ, giáp và con trỏ.
- **Lưu / Tải (`SaveManager`):** Lưu nguyên tử `saves/world.dat` và `saves/player.dat` bằng nhị phân nén GZIP, bảo toàn đầy đủ lưới khối/tường, `rngSeed` (giữ đúng `surfaceY`), sương mù, rương, thời gian, vị trí, HP/MP, túi đồ và giáp.
- **Biome:** Tuyết ở cột `0–95`, Rừng ở cột `96–303` và Sa mạc ở cột `304–399`. Mỗi vùng có địa tầng và thảm thực vật riêng. Dùng thế giới mới để sinh các địa tầng Wave 2. Tải save cũ sẽ giữ lưới khối và tường đã lưu.
- **Hang động ngầm:** Đục mạng túi hang (3 bước cellular automata, bảo vệ vùng dưới spawn) giữ nguyên tường nền phía sau, kèm 3 cửa hang thông lên mặt đất.
- **Quặng & Đá quý phân tầng:** Đồng (`>= surfaceY + 6`), Amethyst (`>= surfaceY + 14`), Sắt (`>= surfaceY + 24`), Ruby (`>= surfaceY + 40`, trên đá), Vàng (`>= surfaceY + 50`) rải theo cụm random-walk; quặng `Demonite` chủ yếu rơi từ Boss Eye of Cthulhu.
- **Cây gỗ:** Sinh trên mặt cỏ cao `4–7` ô (`TreeTrunkBlock`), tránh vùng spawn và cách nhau tối thiểu `5` ô; chặt bằng Rìu làm rụng dây chuyền lên ngọn và rơi `ITEM_WOOD`.
- **Ánh sáng (`LightMap`):** Lưới `0..15` dùng BFS hàng đợi mảng tĩnh Zero-GC, chỉ tính lại khi `dirty` hoặc bậc sáng trời thay đổi (`15` ban ngày, `5` ban đêm). Ánh sáng trời chiếu qua ô không che kín và không có tường nền; Đuốc phát mức `15`; ô thoáng suy giảm `1`, khối che kín suy giảm `3`.

| Mã | Khối (`Block`) | Rắn | Che kín | Công cụ | Sức đào | Phát sáng | Rơi (`Lootable`) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | `AirBlock` | Không | Không | — | 0 | 0 | Không |
| 1 | `GrassBlock` | Có | Có | `PICKAXE` | 5 | 0 | `ITEM_GRASS` (1) |
| 2 | `DirtBlock` | Có | Có | `PICKAXE` | 5 | 0 | `ITEM_DIRT` (1) |
| 3 | `StoneBlock` | Có | Có | `PICKAXE` | 8 | 0 | `ITEM_STONE` (1) |
| 4 | `WorkbenchBlock` | Có | Không | `PICKAXE` | 5 | 0 | `ITEM_WORKBENCH` (1) |
| 5 | `StoneBrickBlock` | Có | Có | `PICKAXE` | 8 | 0 | `ITEM_STONE_BRICK` (1) |
| 6 | `OreBlock` (Đồng) | Có | Có | `PICKAXE` | 10 | 0 | `ITEM_COPPER_ORE` (1) |
| 7 | `OreBlock` (Sắt) | Có | Có | `PICKAXE` | 20 | 0 | `ITEM_IRON_ORE` (1) |
| 8 | `OreBlock` (Vàng) | Có | Có | `PICKAXE` | 30 | 0 | `ITEM_GOLD_ORE` (1) |
| 9 | `WoodBlock` | Có | Có | `PICKAXE` | 5 | 0 | `ITEM_WOOD` (1) |
| 10 | `TreeTrunkBlock` | Không | Không | `AXE` | 10 | 0 | `ITEM_WOOD` (1/ô) |
| 11 | `TorchBlock` | Không | Không | `PICKAXE` | 1 | 15 | `ITEM_TORCH` (1) |
| 12 | `PlatformBlock` | Sàn 1 chiều | Không | `PICKAXE` | 5 | 0 | `ITEM_PLATFORM` (1) |
| 13 | `DoorClosedBlock` | Có | Không | `PICKAXE` | 5 | 0 | `ITEM_DOOR` (1) |
| 14 | `DoorOpenBlock` | Không | Không | `PICKAXE` | 5 | 0 | `ITEM_DOOR` (1) |
| 15 | `ChestBlock` | Không | Không | `PICKAXE` | 5 | 0 | `ITEM_CHEST` (1) |
| 16 | `OreBlock` (Amethyst) | Có | Có | `PICKAXE` | 10 | 0 | `ITEM_AMETHYST` (1) |
| 17 | `OreBlock` (Ruby) | Có | Có | `PICKAXE` | 20 | 0 | `ITEM_RUBY` (1) |
| 18 | `OreBlock` (Demonite) | Có | Có | `PICKAXE` | 30 | 0 | `ITEM_DEMONITE_ORE` (1) |

| Mã | Tường nền (`Wall`) | Hiển thị | Phá được | Sức búa tối thiểu | Vật phẩm rơi |
| --- | --- | --- | --- | --- | --- |
| 0 | `AirWall` | Không | Không | 0 | Không |
| 1 | `DirtWall` | Có | Có | 5 | `ITEM_DIRT_WALL` (1) |
| 2 | `StoneWall` | Có | Có | 8 | `ITEM_STONE_WALL` (1) |

- **Chu kỳ Ngày/Đêm (`WorldTime`):** Dài `7.200` tick (2 phút ở 60 UPS). Tick `0..4.319` là pha `Ngày` (`DayPhase`), tick `4.320..7.199` là pha `Đêm` (`NightPhase`). Hoàng hôn (`3.720..4.319`) và bình minh (`6.600..7.199`) chuyển mượt qua 17 bậc bầu trời (`0..16`) và 13 bậc bóng tối (`0..12`).

### 3. Túi đồ, giáp, phụ kiện, chế tạo và điều khiển

Người chơi sở hữu `Inventory` gồm `36` ô (`0..8` là Hotbar, `9..35` là 3 hàng túi phụ, trần xếp chồng `999`/ô), `3` ô Giáp (`HELMET`, `CHESTPLATE`, `LEGGINGS`) cộng tổng Phòng thủ `defense` (giảm sát thương nhận vào theo `Math.max(1, rawDamage - defense)`), và thanh Mana `100 MP` (trễ hồi `90` tick sau khi thi triển, rồi hồi `+1 MP` mỗi `4` tick khi đứng yên hoặc `8` tick khi di chuyển). Khởi đầu cấp sẵn 4 ô: `1: Cuốc`, `2: Búa`, `3: Kiếm`, `4: Rìu`.

| Mã | Vật phẩm (`Item`) | Nhóm | Thông số / Hành vi chính |
| --- | --- | --- | --- |
| 1, 24–26 | Cuốc Khởi đầu / Đồng / Sắt / Vàng (`PickaxeItem`) | `ToolItem` | Sức đào `10 / 20 / 30 / 40`, nhịp `10 / 9 / 8 / 7` tick. |
| 2 | Búa (`HammerItem`) | `ToolItem` | Đập tường nền tại ô `AirBlock` trong tầm 5,5 ô (sức mạnh 10). |
| 3, 27, 14, 28, 42 | Kiếm Khởi đầu / Đồng / Sắt / Vàng / Light's Bane (`SwordItem`) | `WeaponItem` | Quét hộp `44 × 48 px`, sát thương `15 / 20 / 28 / 38 / 48`, nhịp `14 / 13 / 12 / 11 / 10` tick. |
| 15 | Rìu (`AxeItem`) | `ToolItem` | Chặt thân cây (`ToolType.AXE`, sức mạnh 10, nhịp 11 tick), đốn dây chuyền lên ngọn. |
| 35–39 | Cung Gỗ / Đồng / Sắt / Vàng / Demon Bow (`BowItem`) | `WeaponItem` | Tiêu hao `1 Wooden Arrow`, bắn mũi tên có trọng lực theo hướng chuột (`10 / 14 / 19 / 25 / 34` dmg). |
| 40–41 | Amethyst Staff / Ruby Staff (`StaffItem`) | `WeaponItem` | Tiêu hao `5 / 7 MP`, bắn đạn phép theo hướng chuột (`18 / 28` dmg, Ruby xuyên tối đa 2 mục tiêu). |
| 43–54 | Bộ Giáp Đồng / Sắt / Vàng / Shadow (`ArmorItem`) | `ArmorItem` | 3 mảnh Mũ/Áo/Quần, tổng phòng thủ mỗi bộ `4 / 7 / 13 / 19`; hỗ trợ mặc nhanh bằng click hoặc `Shift+Click`. |
| 34 | Suspicious Looking Eye (`BossSummonItem`) | Triệu hồi | Dùng ban đêm khi chưa có Boss để triệu hồi `Eye of Cthulhu`. |
| 4–6, 11–12, 16–23, 32 | Khối đặt lưới (`BlockItem`) | `PlaceableItem` | Đặt Cỏ, Đất, Đá, Bàn chế tạo, Gạch đá, Gỗ, Quặng Đồng/Sắt/Vàng/Demonite, Đuốc, Sàn, Cửa (2 ô), Rương. |
| 7–8 | Tường Đất/Đá (`WallItem`) | `PlaceableItem` | Đặt tường nền vào ô thoáng có điểm tựa kề. |
| 9, 13 | Thức ăn (`FoodItem`), Bình máu (`PotionItem`) | `ConsumableItem` | Hồi máu khi người chơi đang thiếu HP. |
| 10, 29–31, 33 | Gel, Amethyst, Ruby, Lens, Wooden Arrow (`GelItem`, `MaterialItem`) | Nguyên liệu / Đạn | Nguyên liệu chế tạo Đuốc, Bình máu, Trượng phép, Mắt triệu hồi Boss và đạn cho Cung. |

- **Crafting 2 cột có cuộn:** Phím `C` mở 48 công thức. Chế Deer Thing tại Workbench từ 15 Ice và 2 Lens. Chế Desert Medallion từ 20 Sand và 3 Ruby. Flurry Boots tăng tốc độ chạy như Hermes Boots. Blizzard in a Bottle và Cloud in a Bottle có thể trang bị cùng lúc để nhảy thêm hai lần trên không.
- **Khối tương tác:**
  - `PlatformBlock`: Đứng từ trên xuống, nhảy xuyên từ dưới lên, giữ `S`/`↓` rơi xuyên xuống.
  - `DoorBlock` (`DoorClosedBlock` / `DoorOpenBlock`): Cao 2 ô; chuột phải đóng/mở đồng bộ (từ chối đóng nếu Player hoặc Mob đang đứng trong khung cửa); mất nền bên dưới sẽ tự gãy và rơi `1 ITEM_DOOR`.
  - `ChestBlock` + `ChestStorage[16]`: Chuột phải mở bảng Rương 9 ô đồng thời tự bung Túi đồ 36 ô phía trên để kéo/thả hoặc `Shift+Click` chuyển đồ nhanh; phá rương hoặc phá nền dưới sẽ rơi toàn bộ đồ bên trong và giải phóng slot pool.

| Phím hoặc nút | Thao tác |
| --- | --- |
| A / ← và D / → | Đi trái / đi phải. |
| Space, W hoặc ↑ | Nhảy khi chạm đất. |
| S hoặc ↓ | Rơi xuyên qua `PlatformBlock`. |
| 1–9 | Chọn ô Hotbar tương ứng (`0..8`). |
| E | Mở / đóng Túi đồ 4×9 + 3 ô Giáp (tự đóng Rương và hoàn trả đồ đang cầm về túi). |
| C | Mở / đóng bảng chế tạo 2 cột có cuộn (có thể mở song song với Túi đồ). |
| M | Mở / đóng bản đồ toàn thế giới có Fog of War. |
| ESC | Đóng các bảng UI đang mở (và hoàn trả đồ trên con trỏ), hoặc mở / đóng Pause Menu (`Tiếp tục`, `Lưu game`, `Về Menu`, thanh chỉnh âm lượng Nhạc/SFX). |
| Chuột trái / Kéo–thả | Dùng vật phẩm / ngắm bắn 360°; khi mở UI: click-cầm/click-thả hoặc giữ-kéo-thả giữa Túi, Giáp và Rương; click ngoài UI để ném đồ đang cầm ra đất. |
| Chuột phải | Tương tác `Interactable` trong tầm 5,5 ô; trên ô Túi/Rương đang mở: tách 1 đơn vị lên con trỏ. |
| Shift + Chuột trái | Mặc/tháo nhanh Giáp hoặc chuyển nhanh cả stack giữa Túi 36 ô và Rương. |
| Con lăn chuột / Nút `▲` `▼` | Cuộn danh sách công thức trong bảng Crafting. |

### 4. Thực thể sống, đạn và boss

- **Vật lý & Camera:** Hitbox người chơi `24 × 44 px`, tốc độ ngang `4 px/tick`, lực nhảy `10,5 px/tick`, trọng lực `0,55 px/tick²`, tốc độ rơi tối đa `14 px/tick`. Camera nội suy 15% mỗi tick và kẹp trong bản đồ.
- **Chiến đấu & Hồi sinh:** `LivingEntity` quản lý máu, hook `mitigateDamage(int)`, miễn thương `20` tick và khóa đẩy lùi `8` tick. Người chơi có `100 HP` và `100 MP`; khi máu về `0`, tự hồi sinh đầy HP/MP tại điểm xuất phát với `60` tick miễn thương, hoàn trả đồ trên con trỏ và giữ nguyên túi đồ + giáp.
- **Đạn (`Projectile` & `ProjectilePool`):** Pool cố định `128` đạn Zero-GC dùng chung cho đạn người chơi (`TYPE_WOODEN_ARROW` có trọng lực, `TYPE_AMETHYST_BOLT`, `TYPE_RUBY_BOLT` xuyên 2 mục tiêu) và đạn quái (`TYPE_DARK_CASTER_BOLT` xuyên tường).
- **Vật phẩm rơi (`DroppedItem`):** Pool cố định `128` phần tử (`14 × 14 px`), trễ nhặt `12` tick, tự gộp cụm cùng loại trong bán kính `28 px`, tự hút về người chơi trong bán kính `56 px`.
- **Sinh vật:** Pool 60 bản thể, tối đa 14 mob thường hoạt động cùng lúc. Ice Slime và Spiked Ice Slime xuất hiện ở Tuyết. Sand Slime xuất hiện ở Sa mạc.
- **Boss:** Mỗi trận chỉ có một boss. Dùng Suspicious Looking Eye vào ban đêm để gọi Eye of Cthulhu (1.000 HP), Deer Thing ở Tuyết để gọi Deerclops (1.500 HP), hoặc Desert Medallion ở Sa mạc để gọi Desert Scourge (1.400 HP). Có thể đánh trúng cả 12 đốt của Desert Scourge bằng vũ khí cận chiến hoặc đạn.

### 5. Đồ họa, Âm thanh và Hiệu năng

- **Đồ họa:** Cửa sổ `1280 × 720 px` phóng ảnh nearest-neighbor. Sprite, góc xoay của Desert Scourge và chữ số đến 1.500 được chuẩn bị khi khởi động. HUD hiển thị biome hiện tại và thanh máu boss, còn minimap hiển thị địa hình đã khám phá.
- **Âm thanh:** Java Sound phát PCM 16-bit mono 22.050 Hz từ tệp WAV theo khối 8 KiB. Trong trận, ưu tiên là Boss → Tuyết → Sa mạc → Đêm → Ngày. Menu dùng track riêng.
