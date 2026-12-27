# Syrette

**English** · [한국어](#한국어)

Auto-injector syringes and medicine for Minecraft 1.21.1 (NeoForge 21.1). MIT license.
Made for the "the city" modpack, but works on its own. **0.9.0 is the first public beta** — recipes and numbers are not final.

- **13 injectors** in four tiers (first aid, antidote, vaccine, stamina / painkiller, stimulant, cleanse, mana / combat, advanced stimulant, berserk, focus / regeneration)
- **Potion → injector**: empty syringe + any drinkable potion = injector with the same effects and duration (bottle returned)
- **Injector cases** (6 / 8 slots, 16 per slot): hold **H** for a radial wheel and inject without opening the inventory; own **Curios** slot (optional)
- **Drug tolerance** per family (using the same kind again and again makes it weaker for a while)
- **Injection animation** made in Blockbench (needs Player Animator; a simple built-in motion is used without it)
- Attributes `syrette:use_speed`, `syrette:tolerance_decay`, `syrette:tolerance_cap`; crafting unlock table driven by player tags (off by default)
- Event hooks `Inject.Pre` / `Inject.Post` for add-ons (Frayed)
- Optional mods: Curios API, Player Animator, JEI, Iron's Spells 'n Spellbooks (mana injector)
- Config: `config/syrette.properties`

Build: plain `javac` against the game jars, see the build section below (Korean) and `build.sh`. Changes: `CHANGELOG.md` (Korean). CurseForge page text: `docs/CURSEFORGE.md` (English + Korean).

---

<a id="한국어"></a>
# Syrette

주사기·의약품 모드 (Minecraft 1.21.1 · NeoForge 21.1, MIT). the city 모드팩용이지만 단독으로도 씀. **0.9.0 = 첫 공개 베타**, CurseForge 소개 글은 `docs/CURSEFORGE.md`, 로고 `res/logo.png`(`tools/make_logo.py`).
주사기 13종 · 포션 → 주사기 · 케이스(전용 Curios 칸·휠) · 약물 내성 · 제작 해금 표(기본 꺼짐).
애드온 Frayed가 `Inject.Pre/Post` 이벤트에 붙음. 변경 기록은 `CHANGELOG.md`.

## 파일 안내

| 파일 | 역할 |
|---|---|
| `Syrette` | 시작점. 등록·각 기능 init |
| `Cfg` | 설정 `config/syrette.properties` (debug, unlock_tag_prefix, 효과 이름 키워드, 내성 수치) |
| `InjectorType` | 주사기 13종 정의(티어·계열·사용 시간·색)와 효과 |
| `InjectorItem` · `PotionInjectorItem` | 손에 든 주사기 사용(우클릭 꾹) |
| `PotionInjectorRecipe` | 빈 주사기 + 마시는 포션 → 포션 주사기(효과·시간 그대로, 병 돌려줌) |
| `CaseItem` · `CaseMenu` · `client/CaseScreen` | 케이스 6칸/8칸, 칸당 16개. 손에 들고 우클릭 = 케이스 창, 인벤토리에서 번들처럼 우클릭도 됨 |
| `CaseRing` | 케이스 칸 번호 → 방향(0~3번 = 12·3·6·9시 고정, 나머지는 사이). 케이스 창과 휠이 같이 씀 |
| `CaseFinder` · `compat/CuriosHook` | 케이스 찾기: Curios `injector_case` 칸 → 왼손 → 인벤토리 |
| `CaseInjection` | 휠로 고른 주사(서버가 사용 시간 뒤에 놓음) + 패킷 |
| `Inject` | 주사 한 번(효과·내성·소리). `Inject.Pre`(취소 가능)·`Inject.Post` 이벤트 = 애드온(Frayed) 연결점 |
| `Tolerance` | 약물 내성(계열별, 시간 따라 줄어듦, 죽으면 0) |
| `ModEffects` · `Effects` | 상태 효과와 이벤트 처리 |
| `bench/` · `client/BenchScreen` · `compat/JeiBenchCategory` | 주사기 조제대(0.9.2): 블록·창(조제 탭 + 주사기 탭)·제작법 `syrette:injecting`·JEI 탭 |
| `client/Ui` | 둥근 창·칸·버튼 그리기 |
| `ModAttributes` | `syrette:use_speed` · `tolerance_decay` · `tolerance_cap` (퍽이 코드 없이 올림) |
| `Unlock` | 제작 해금 표 `data/*/syrette_unlock/*.json` (접두사 설정이 비면 꺼짐) |
| `Commands` | `/syrette tolerance [reset]`, `/syrette rank` |
| `client/PenRig` · `client/PenPlayer` | 1인칭 주사 애니메이션(뼈·키 계산 · 그리기·소리). `assets/syrette/syrette_anim/`의 `pen.*`와 케이스 `case_large`·`case_small`(0.9.6, 휠 주사 = 케이스에서 꺼내기), F3+T로 다시 읽음 |
| `client/ClientSetup` · `client/WheelScreen` | 휠 키(기본 H), 팔뚝 꽂기 모션(다른 팔 그리기 포함), 진행 막대, 포션 색, 진통제·집중 화면 효과 |

데이터: 태그 `syrette:injectors` · `tier_2`~`tier_5` · `cases`, Curios 칸 `injector_case`, 해금 표 `syrette_unlock/pharma.json`.

## 빌드 (Gradle 없이 javac)
1. 컴파일용 jar를 한 폴더에 모음(jar에 넣지 않음). D PC `curseforge\minecraft\Install\libraries`와 인스턴스 `mods`에서:
   `client-1.21.1-20240808.144430-srg.jar`(이름은 srg지만 모장 이름), `neoforge-21.1.265-client.jar`, `neoforge-21.1.265-universal.jar`,
   `bus-8.0.5`, `loader-4.0.45`, `mergetool-2.0.0-api`, brigadier 1.3.10, datafixerupper 8.0.16, authlib 6.0.54, logging 1.2.7,
   guava 32.1.2, netty buffer·common·transport·codec 4.1.97, fastutil 8.5.12, slf4j-api 2.0.9, joml 1.10.5, commons-lang3 3.14.0,
   `curios-neoforge-9.6.1-1.21.1.jar`
   (gson은 폴더가 깊어 못 가져옴 → JSON은 자체 파서 JsonLite)
2. `./build.sh <jar 폴더>` → `syrette.jar` (파일 이름 고정, 버전은 mods.toml)
3. 그림·소리·데이터 JSON은 `tools/make_assets.py`로 다시 만들 수 있음(PIL·ffmpeg 필요)

## 규칙
- 버전을 올리면 `res/META-INF/neoforge.mods.toml` version, `Syrette.VERSION`, CHANGELOG를 같이 고침
- 다른 모드는 선택 연동(없어도 안 튕김). Curios·Iron's Spells는 있을 때만
- 외부 그림·소리·이름을 넣지 않음(출처 규칙: 프로젝트 문서 `새모드-출처-규칙`). 참고한 코드는 `THIRD_PARTY_NOTICES`에
