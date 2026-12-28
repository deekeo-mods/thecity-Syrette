# Syrette

**Auto-injector syringes and medicine for Minecraft 1.21.1 (NeoForge).**

## Features
- **Injector Bench** — fill syringes here: syringe + up to 3 ingredients, plus a Syringe tab that turns potions from your inventory into injectors with one click
- **32 injectors** in four tiers — 29 work with Syrette alone, the rest turn on only when the matching mod is installed (otherwise they are hidden and have no recipe)
  - Tier 2: First Aid, Antidote, Endurance (Satiety without Farmer's Delight), Mining, Dolphin · Vaccine (The Hordes) · Hemostatic, Light Load, Climbing
  - Tier 3: Painkiller, Stimulant, Cleansing, Heart Tonic, Shield, XP Boost, Advanced Mining, Conduit, Luck · Mana (Iron's Spells 'n Spellbooks) · Evasion, Stealth, Brute Force, Marksman · Calming (needs the upcoming Frayed add-on)
  - Tier 4: Combat, Strong Stimulant, Berserk, Focus, Resistance, Advanced XP Boost · Heavy Armor
  - Tier 5: Regeneration
  - Every tooltip lists the effects with numbers.
  - **[Full injector table — effects, durations and required mods](https://github.com/deekeo-mods/thecity-Syrette/blob/main/docs/INJECTORS.md)**
- **Potion → injector**: at the bench, empty syringe + a beneficial vanilla potion = an injector with the same effects and duration (bottle returned). The Syringe tab lists every potion — click Make for one, Shift-click for as many as you can. Potions whose effect already has its own injector are not used.
- **Injector cases**: 6-slot and 8-slot cases, 16 injectors per slot. Hold **H** to open a radial wheel and inject without opening your inventory — the wheel uses the same positions as the case slots, with four slots always fixed at 12, 3, 6 and 9 o'clock. Cases get their own **Curios** slot (optional).
- **Injection animation**: take the injector out, pull the cap, inject. From the wheel, you take it out of a 3D case that shows what is really inside. First person needs no other mod; the third-person animation needs Player Animator (without it a simple built-in motion is used). After injecting you toss the empty syringe, and if you hold more you take a new one out after a short moment.
- Attribute for other mods / skill trees: `syrette:use_speed`.
- Optional crafting unlock table driven by player tags (off by default).

## Optional mods
| Mod | What it adds |
|---|---|
| Curios API | Dedicated injector case slot |
| Player Animator | Third-person injection animation |
| JEI | Injector Bench recipe tab (incl. one recipe per potion), with the + transfer button |
| Iron's Spells 'n Spellbooks | Mana injector |
| The Hordes | Vaccine injector (infection immunity) |
| Farmer's Delight | Endurance injector (no hunger for 10 min) instead of Satiety |
| Thirst Was Reclaimed | Endurance / Satiety also stops thirst |
| TaCZ + Gunsmith Lib | Focus: less gun recoil · Strong Stimulant: faster reload |

## Config
`config/syrette.properties` — unlock tag prefix (empty = everything unlocked), effect keywords, allowed / blocked potions for potion injectors, gun bonuses, evasion chance, empty syringe toss on/off, refill time.

Bench recipes use the `syrette:injecting` recipe type (`base` + up to 3 `reagents` → `result`), so datapacks, KubeJS and add-ons can add or change them.

## Feedback
Bug reports and ideas are always welcome.

## License
MIT. All art, models, sounds and code were made for this mod, nothing is taken from other mods (see THIRD_PARTY_NOTICES in the jar).

AI disclosure: the code, icons, logo, 3D models, animations and sounds were made with AI assistance. Icons are drawn by scripts (Claude), sounds are synthesized by code (Claude and Google Gemini), and the models and animations were made in Blockbench with help from Claude. No AI image or audio generator was used.

---

# Syrette

**마인크래프트 1.21.1(NeoForge)용 자가주사기·의약품 모드.**

## 기능
- **주사기 조제대** — 주사기 + 재료 3개까지로 주사기를 채워요. 주사기 탭에서는 인벤토리의 포션을 버튼 하나로 포션 주사기로 바꿔요
- **주사기 32종**(티어 4단계) — 29종은 Syrette만 있으면 되고, 나머지는 그 모드가 있을 때만 켜져요(없으면 숨고 제작법도 안 생겨요)
  - 2티어: 응급 · 해독 · 지구력(Farmer's Delight 없으면 포만) · 채굴 · 돌고래 · 백신(The Hordes) · 지혈 · 경량화 · 등반
  - 3티어: 진통제 · 자극제 · 정화 · 강심 · 보호막 · 경험치 증폭 · 고급 채굴 · 전달체 · 행운 · 마나(Iron's Spells) · 회피 · 은신 · 괴력 · 조준 · 진정(곧 나올 애드온 Frayed 필요)
  - 4티어: 전투 · 고급 자극제 · 광폭화 · 집중 · 저항 · 고급 경험치 증폭 · 중장갑
  - 5티어: 재생
  - 설명칸에 효과가 숫자로 나와요
  - **[주사기 효과 전체 표 — 효과·시간·필요한 모드](https://github.com/deekeo-mods/thecity-Syrette/blob/main/docs/INJECTORS.md)**
- **포션 → 주사기**: 조제대에서 빈 주사기 + 이로운 바닐라 포션 = 같은 효과·시간의 주사기(병은 돌려받음). 주사기 탭에 포션마다 한 줄 — [제작] 1개, 시프트 + 클릭 = 될 만큼 전부. 효과가 정식 주사기에 이미 있는 포션은 안 써요
- **주사기 케이스**: 6칸·8칸, 칸당 16개. **H 꾹** → 원형 휠로 인벤토리를 안 열고 바로 주사(휠 칸 위치 = 케이스 칸 위치, 12·3·6·9시는 늘 같은 칸). **Curios** 전용 칸(선택)
- **주사 애니메이션**: 꺼내기 → 뚜껑 뽑기 → 주사. 휠로 놓으면 3D 케이스에서 꺼내는 동작부터 나오고, 케이스 안에는 실제로 든 주사기가 보여요. 1인칭은 다른 모드가 필요 없고, 3인칭 동작은 Player Animator가 필요해요(없으면 기본 동작). 주사가 끝나면 빈 주사기를 버리고, 더 들고 있으면 잠시 뒤 새로 꺼냄
- 다른 모드·스킬트리용 속성: `syrette:use_speed`
- 플레이어 태그로 제작을 해금하는 표(기본 꺼짐)

## 선택 모드
| 모드 | 추가되는 것 |
|---|---|
| Curios API | 케이스 전용 칸 |
| Player Animator | 3인칭 주사 애니메이션 |
| JEI | 주사기 조제대 제작법 탭(포션마다 한 줄 포함), + 버튼으로 재료 옮기기 |
| Iron's Spells 'n Spellbooks | 마나 주사 |
| The Hordes | 백신 주사(감염 면역) |
| Farmer's Delight | 지구력 주사(10분 배고픔 안 닳음), 없으면 포만 주사 |
| Thirst Was Reclaimed | 지구력·포만 주사에 갈증 억제 |
| TaCZ + Gunsmith Lib | 집중: 총 반동 감소 · 고급 자극제: 재장전 빨라짐 |

## 설정
`config/syrette.properties` — 해금 태그 접두사(비우면 전부 열림), 효과 이름 키워드, 포션 주사기 허용·차단 포션, 총 보너스, 회피 확률, 빈 주사기 버리기 켜기/끄기, 다시 꺼내는 시간.

조제대 제작법은 `syrette:injecting` 형식(`base` + `reagents` 3개까지 → `result`)이라 데이터팩·KubeJS·애드온이 더하거나 바꿀 수 있어요.

## 의견
버그나 아이디어 제보 바랍니다.

## 라이선스
MIT. 그림·모델·소리·코드는 모두 이 모드용으로 만든 것이고 다른 모드에서 가져온 것은 없어요(jar 안 THIRD_PARTY_NOTICES).

AI 사용 안내: 코드·아이콘·로고·3D 모델·애니메이션·소리는 AI의 도움으로 만들었어요. 아이콘은 스크립트로 그렸고(Claude), 소리는 코드로 합성했고(Claude·구글 제미나이), 모델과 애니메이션은 Claude의 도움으로 Blockbench에서 만들었어요. AI 그림·소리 생성기는 쓰지 않았어요.
