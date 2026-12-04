# Syrette (Beta)

**Auto-injector syringes and medicine for Minecraft 1.21.1 (NeoForge).**

> Beta (0.9.x): recipes and numbers are not final and may change.

## Features
- **13 injectors** in four tiers
  - Tier 2: First Aid, Antidote, Vaccine, Stamina
  - Tier 3: Painkiller, Stimulant, Cleanse, Mana (only with Iron's Spells 'n Spellbooks)
  - Tier 4: Combat, Advanced Stimulant, Berserk, Focus
  - Tier 5: Regeneration
- **Potion → injector**: empty syringe + any drinkable potion = an injector with the same effects and duration (bottle returned). Works with potions from other mods.
- **Injector cases**: 6-slot and 9-slot cases, 16 injectors per slot. Hold **H** to open a radial wheel and inject without opening your inventory. Cases get their own **Curios** slot (optional).
- **Drug tolerance**: using the same family again and again makes it weaker for a while.
- **Injection animation**: first and third person, made in Blockbench (needs Player Animator; without it a simple built-in motion is used). After injecting you toss the empty syringe, and if you hold more you take a new one out after a short moment.
- Attributes for other mods / skill trees: `syrette:use_speed`, `syrette:tolerance_decay`, `syrette:tolerance_cap`.
- Optional crafting unlock table driven by player tags (off by default).

## Optional mods
| Mod | What it adds |
|---|---|
| Curios API | Dedicated injector case slot |
| Player Animator | Blockbench injection animation |
| JEI | Potion → injector recipes shown per potion |
| Iron's Spells 'n Spellbooks | Mana injector |

## Config
`config/syrette.properties` — tolerance numbers, unlock tag prefix (empty = everything unlocked), effect keywords, empty syringe toss on/off, refill time.

## License
MIT. All art, models, sounds and code are original (see THIRD_PARTY_NOTICES in the jar).

---

# Syrette (베타)

**마인크래프트 1.21.1(NeoForge)용 자가주사기·의약품 모드.**

> 베타(0.9.x): 제작법과 수치는 아직 정해지지 않았고 바뀔 수 있어요.

## 기능
- **주사기 13종**(티어 4단계)
  - 2티어: 응급 · 해독 · 백신 · 지구력
  - 3티어: 진통제 · 자극제 · 정화 · 마나(Iron's Spells 있을 때만)
  - 4티어: 전투 · 고급 자극제 · 광폭화 · 집중
  - 5티어: 재생
- **포션 → 주사기**: 빈 주사기 + 마시는 포션 = 같은 효과·시간의 주사기(병은 돌려받음). 다른 모드 포션도 됨
- **주사기 케이스**: 6칸·9칸, 칸당 16개. **H 꾹** → 원형 휠로 인벤토리를 안 열고 바로 주사. **Curios** 전용 칸(선택)
- **약물 내성**: 같은 계열을 연달아 쓰면 한동안 효과가 약해짐
- **주사 애니메이션**: 1인칭·3인칭, Blockbench로 제작(Player Animator 필요, 없으면 기본 동작). 주사가 끝나면 빈 주사기를 버리고, 더 들고 있으면 잠시 뒤 새로 꺼냄
- 다른 모드·스킬트리용 속성: `syrette:use_speed`, `syrette:tolerance_decay`, `syrette:tolerance_cap`
- 플레이어 태그로 제작을 해금하는 표(기본 꺼짐)

## 선택 모드
| 모드 | 추가되는 것 |
|---|---|
| Curios API | 케이스 전용 칸 |
| Player Animator | Blockbench 주사 애니메이션 |
| JEI | 포션마다 주사기 제작법 표시 |
| Iron's Spells 'n Spellbooks | 마나 주사 |

## 설정
`config/syrette.properties` — 내성 수치, 해금 태그 접두사(비우면 전부 열림), 효과 이름 키워드, 빈 주사기 버리기 켜기/끄기, 다시 꺼내는 시간.

## 라이선스
MIT. 그림·모델·소리·코드는 모두 직접 만든 것(jar 안 THIRD_PARTY_NOTICES).
