# Terraria 35

Terraria 35 là game 2D chơi đơn bằng Java mang vòng lặp sinh tồn cốt lõi của Terraria: chu kỳ Ngày/Đêm, hang động ngầm, quặng phân tầng Đồng → Sắt → Vàng, chặt cây lấy gỗ, ánh sáng BFS theo độ sâu & Đuốc, bảng chế tạo 2 cột, nâng cấp Cuốc/Kiếm, khối tương tác (`Platform`, `Door`, `Chest`) và sinh vật theo 3 chiến lược AI.

## Phần A — Đặc tả phiên bản hiện tại

### 1. Cấu trúc và cách chạy

| Vị trí | Trách nhiệm |
| --- | --- |
| `core/{Main,GameEngine}.java` | Cửa sổ Swing, Canvas AWT, ba bộ đệm, vòng lặp 60 UPS/60 FPS, điều phối đa hình `Item.use(...)`, `Interactable.interact(...)`, UI Crafting và Rương. |
| `world/{World,WorldGenerator,LightMap,ChestStorage,Lootable}.java` | Lưới khối & tường `400 × 150`, sinh địa hình/hang động/quặng/cây, ánh sáng BFS Zero-GC, Object Pool `DroppedItem[128]`, `Mob[32]`, `ChestStorage[16]` và bảng mã `Lootable`. |
| `world/time/{TimePhase,DayPhase,NightPhase,WorldTime}.java` | Bộ đếm chu kỳ Ngày/Đêm `7.200` tick và hai pha thời gian đa hình. |
| `world/block/{Block,ToolType,Interactable,AirBlock,GrassBlock,DirtBlock,StoneBlock,WorkbenchBlock,StoneBrickBlock,OreBlock,WoodBlock,TreeTrunkBlock,TorchBlock,PlatformBlock,DoorBlock,DoorClosedBlock,DoorOpenBlock,ChestBlock}.java` | Hệ thống Flyweight `Block` (`0..15`) đa hình độ mờ, phát sáng, loại công cụ, biến thể vẽ và giao diện `Interactable`. |
| `world/wall/{Wall,AirWall,DirtWall,StoneWall}.java` | Lớp trừu tượng `Wall implements Lootable` và ba Flyweight tường nền (`0..2`). |
| `world/item/{Usable,Item,ToolItem,WeaponItem,PlaceableItem,BlockItem,WallItem}` + `Pickaxe/`, `Hammer/`, `Axe/`, `Sword/`, `Consumable/`, `NormalItem/` | Hệ thống Flyweight `Item` (`1..28`) cho Cuốc/Kiếm đa bậc, Búa, Rìu, khối/tường đặt lưới, vật phẩm tiêu hao và nguyên liệu. |
| `world/crafting/{Craftable,Recipe,HandRecipe,StationRecipe}.java` | 15 công thức chế tạo bằng tay và tại `WorkbenchBlock`. |
| `world/entity/{Entity,Damageable,LivingEntity,Player,DroppedItem,MobBehavior,PassiveBehavior,NeutralBehavior,HostileBehavior,Mob,BunnyMob,SlimeMob,ZombieMob,WolfMob}.java` | Hitbox, va chạm rắn & sàn 1 chiều, chiến đấu, Hotbar 9 ô, vật phẩm rơi và 4 loài sinh vật. |
| `client/{AssetManager,AudioManager,Camera,InputHandler,WorldRenderer}.java` | Nạp sprite thực tế từ `CalamityTexturePack/Content/Images/`, bảng màu ánh sáng & chuỗi cache Zero-GC, nhạc nền, camera, nhập liệu và trình vẽ đa lớp. |

Mã nguồn Java nằm trong `src/main/java` và kiểm thử tự động (`java -ea`) nằm trong `src/test/java`. Dự án chỉ dùng API chuẩn của JDK (Java 17+, UTF-8).

```powershell
$source = Get-ChildItem src/main/java -Recurse -Filter '*.java' | ForEach-Object FullName
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -d target/classes $source
& "$env:JAVA_HOME\bin\java.exe" -cp target/classes core.Main
```

### 2. Thế giới, khối, tường nền, ánh sáng và chu kỳ Ngày/Đêm

Lưới có `400 × 150` ô, mỗi ô `32 × 32 px` (`12.800 × 4.800 px`), lưu trong hai mảng phẳng `60.000` byte (`tiles` và `walls`). `WorldGenerator` dùng hạt giống xác định `xorshift64` sinh:
- **Bề mặt & Đất/Đá:** Mặt cỏ ở hàng `45–72`, bên dưới `4–7` ô đất (`DirtWall`) và đá (`StoneWall`) tới đáy.
- **Hang động ngầm:** Đục mạng túi hang (3 bước cellular automata, bảo vệ vùng dưới spawn) giữ nguyên tường nền phía sau, kèm 3 cửa hang thông lên mặt đất.
- **Quặng phân tầng:** Đồng (`>= surfaceY + 6`), Sắt (`>= surfaceY + 24`), Vàng (`>= surfaceY + 50`) rải theo cụm random-walk trên đất/đá.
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

| Mã | Tường nền (`Wall`) | Hiển thị | Phá được | Sức búa tối thiểu | Vật phẩm rơi |
| --- | --- | --- | --- | --- | --- |
| 0 | `AirWall` | Không | Không | 0 | Không |
| 1 | `DirtWall` | Có | Có | 5 | `ITEM_DIRT_WALL` (1) |
| 2 | `StoneWall` | Có | Có | 8 | `ITEM_STONE_WALL` (1) |

- **Chu kỳ Ngày/Đêm (`WorldTime`):** Dài `7.200` tick (2 phút ở 60 UPS). Tick `0..4.319` là pha `Ngày` (`DayPhase`), tick `4.320..7.199` là pha `Đêm` (`NightPhase`). Hoàng hôn (`3.720..4.319`) và bình minh (`6.600..7.199`) chuyển mượt qua 17 bậc bầu trời (`0..16`) và 13 bậc bóng tối (`0..12`).

### 3. Vật phẩm (`1..28`), Crafting 2 cột, Khối tương tác và Điều khiển

Người chơi sở hữu Hotbar 9 ô (trần xếp chồng `999`/ô), khởi đầu có sẵn 4 ô: `1: Cuốc`, `2: Búa`, `3: Kiếm`, `4: Rìu`; các ô `5–9` trống.

| Mã | Vật phẩm (`Item`) | Nhóm | Thông số / Hành vi chính |
| --- | --- | --- | --- |
| 1, 24, 25, 26 | Cuốc Khởi đầu / Đồng / Sắt / Vàng (`PickaxeItem`) | `ToolItem` | Sức đào `10 / 20 / 30 / 40`, nhịp `10 / 9 / 8 / 7` tick. |
| 2 | Búa (`HammerItem`) | `ToolItem` | Đập tường nền tại ô `AirBlock` trong tầm 5,5 ô (sức mạnh 10). |
| 3, 27, 14, 28 | Kiếm Khởi đầu / Đồng / Sắt / Vàng (`SwordItem`) | `WeaponItem` | Quét hộp `44 × 48 px`, sát thương `15 / 20 / 28 / 38`, nhịp `14 / 13 / 12 / 11` tick. |
| 15 | Rìu (`AxeItem`) | `ToolItem` | Chặt thân cây (`ToolType.AXE`, sức mạnh 10, nhịp 11 tick), đốn dây chuyền lên ngọn. |
| 4–6, 11–12, 16–23 | Khối đặt lưới (`BlockItem`) | `PlaceableItem` | Đặt Cỏ, Đất, Đá, Bàn chế tạo, Gạch đá, Gỗ, Quặng Đồng/Sắt/Vàng, Đuốc, Sàn, Cửa (2 ô), Rương. |
| 7–8 | Tường Đất/Đá (`WallItem`) | `PlaceableItem` | Đặt tường nền vào ô thoáng có điểm tựa kề. |
| 9, 13 | Thức ăn (`FoodItem`), Bình máu (`PotionItem`) | `ConsumableItem` | Hồi máu khi người chơi đang thiếu HP. |
| 10 | Gel (`GelItem`) | Nguyên liệu | Rơi từ Slime, dùng chế tạo Đuốc và Bình máu. |

- **Crafting 2 cột (`Recipe`, 15 công thức):** Phím `C` bật/tắt bảng 2 cột (`544 px`), gồm 5 công thức chế tay (`Dirt Wall`, `Stone Wall`, `Workbench`, `Torch`, `Platform`) và 10 công thức cạnh `WorkbenchBlock` (`Stone Brick`, `Potion`, `Door`, `Chest`, cùng bộ Cuốc & Kiếm Đồng/Sắt/Vàng).
- **Khối tương tác:**
  - `PlatformBlock`: Đứng từ trên xuống, nhảy xuyên từ dưới lên, giữ `S`/`↓` rơi xuyên xuống.
  - `DoorBlock` (`DoorClosedBlock` / `DoorOpenBlock`): Cao 2 ô; chuột phải đóng/mở đồng bộ (từ chối đóng nếu Player hoặc Mob đang đứng trong khung cửa); mất nền bên dưới sẽ tự gãy và rơi `1 ITEM_DOOR`.
  - `ChestBlock` + `ChestStorage[16]`: Chuột phải mở bảng 9 ô; click ô Rương để lấy sang Hotbar, click ô Hotbar để cất vào Rương (giữ nguyên phần dư nếu đích đầy); phá rương hoặc phá nền dưới sẽ rơi toàn bộ đồ bên trong và giải phóng slot pool.

| Phím hoặc nút | Thao tác |
| --- | --- |
| A / ← và D / → | Đi trái / đi phải. |
| Space, W hoặc ↑ | Nhảy khi chạm đất. |
| S hoặc ↓ | Rơi xuyên qua `PlatformBlock`. |
| 1–9 | Chọn ô Hotbar tương ứng (`0..8`). |
| C | Mở / đóng bảng chế tạo 2 cột (tự đóng Rương). |
| ESC | Đóng bảng chế tạo hoặc bảng Rương đang mở. |
| Chuột trái | Dùng vật phẩm đang cầm; click ô trên bảng Crafting/Rương/Hotbar để chế tạo hoặc chuyển đồ. |
| Chuột phải | Tương tác đa hình `Interactable` trong tầm 5,5 ô (đóng/mở Cửa, mở/đóng Rương). |

### 4. Thực thể sống, Vật phẩm rơi và Sinh vật (Mob)

- **Vật lý & Camera:** Hitbox người chơi `24 × 44 px`, tốc độ ngang `4 px/tick`, lực nhảy `10,5 px/tick`, trọng lực `0,55 px/tick²`, tốc độ rơi tối đa `14 px/tick`. Camera nội suy 15% mỗi tick và kẹp trong bản đồ.
- **Chiến đấu & Hồi sinh:** `LivingEntity` quản lý máu, miễn thương `20` tick và khóa đẩy lùi `8` tick. Người chơi có `100 HP`; khi máu về `0`, tự hồi sinh đầy máu tại điểm xuất phát với `60` tick miễn thương và giữ nguyên Hotbar.
- **Vật phẩm rơi (`DroppedItem`):** Pool cố định `128` phần tử (`14 × 14 px`), trễ nhặt `12` tick, tự gộp cụm cùng loại trong bán kính `28 px`, tự hút về người chơi trong bán kính `56 px`.
- **Sinh vật (`Mob`):** Pool cố định `32` bản thể (`8 BunnyMob`, `8 SlimeMob`, `8 ZombieMob`, `8 WolfMob`), tối đa `12` con hoạt động đồng thời; sinh mỗi `150` tick ở khoảng cách `24..42` ô ngang và tự thu hồi khi cách quá `65` ô.

### 5. Đồ họa, Âm thanh và Hiệu năng

- **Đồ họa (`AssetManager` & `WorldRenderer`):** Cửa sổ `1280 × 720 px`, phóng ảnh nearest-neighbor. `AssetManager` nạp trực tiếp toàn bộ sprite khối, tường nền, cây (`Tree_Tops_0.png`), vật phẩm (`1..28`), Mob và nhân vật từ `CalamityTexturePack/Content/Images/` một lần lúc khởi động. Trình vẽ duyệt ô giao camera, vẽ tường cho ô `!isFullOpaque()`, vẽ đa hình mọi khối qua `renderVariant(...)`, phủ bóng tối từng ô theo `LightMap`, rồi vẽ HUD, bảng Crafting 2 cột hoặc bảng Rương 9 ô.
- **Âm thanh & Hiệu năng:** Luồng daemon phát nhạc nền bằng Java Sound. Vòng lặp `System.nanoTime()` giữ ổn định `60 UPS / 60 FPS`, toàn bộ bảng màu, `AlphaComposite`, phông chữ, chuỗi số `"0".."999"`, Flyweight, `LightMap` BFS và Object Pool đều cấp phát trước để đạt Zero-GC trong `update()` và `render()`.
