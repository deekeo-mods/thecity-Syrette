# Syrette (Beta)

**Auto-injector syringes and medicine for Minecraft 1.21.1 (NeoForge).**

> Beta (0.9.x): recipes and numbers are not final and may change.

## Features
- **34 injectors** in four tiers — 21 work with Syrette alone, the rest turn on only when the matching mod is installed (otherwise they are hidden and have no recipe)
  - Tier 2: First Aid, Antidote, Endurance (Satiety without Farmer's Delight), Mining, Dolphin · Vaccine (The Hordes) · Hemostatic, Light Load, Climbing (More Potion Effects) · Warming, Cooling (Cold Sweat)
  - Tier 3: Painkiller, Stimulant, Cleansing, Heart Tonic, Shield, XP Boost, Advanced Mining, Conduit, Luck · Mana (Iron's Spells 'n Spellbooks) · Evasion, Calming, Stealth, Brute Force, Marksman (More Potion Effects)
  - Tier 4: Combat, Strong Stimulant, Berserk, Focus, Resistance, Advanced XP Boost · Heavy Armor (More Potion Effects)
  - Tier 5: Regeneration
  - Every tooltip lists the effects with numbers.
- **Potion → injector**: empty syringe + a beneficial vanilla potion = an injector with the same effects and duration (bottle returned). Potions whose effect already has its own injector are not used.
- **Injector cases**: 6-slot and 9-slot cases, 16 injectors per slot. Hold **H** to open a radial wheel and inject without opening your inventory — the wheel uses the same positions as the case slots. Cases get their own **Curios** slot (optional).
- **Injection animation**: first and third person, made in Blockbench (needs Player Animator; without it a simple built-in motion is used). After injecting you toss the empty syringe, and if you hold more you take a new one out after a short moment.
- Attribute for other mods / skill trees: `syrette:use_speed`.
- Optional crafting unlock table driven by player tags (off by default).

## Optional mods
| Mod | What it adds |
|---|---|
| Curios API | Dedicated injector case slot |
| Player Animator | Blockbench injection animation |
| JEI | Potion → injector recipes shown per potion |
| Iron's Spells 'n Spellbooks | Mana injector |
| More Potion Effects | 9 injectors (Hemostatic, Light Load, Climbing, Evasion, Calming, Stealth, Brute Force, Marksman, Heavy Armor) |
| Cold Sweat | Warming and Cooling injectors |
| The Hordes | Vaccine injector (infection immunity) |
| Farmer's Delight | Endurance injector (no hunger for 3 min) instead of Satiety |
| Thirst Was Reclaimed | Endurance / Satiety also stops thirst |
| TaCZ + Gunsmith Lib | Focus: less gun recoil · Strong Stimulant: faster reload |

## Config
`config/syrette.properties` — unlock tag prefix (empty = everything unlocked), effect keywords, allowed / blocked potions for potion injectors, gun bonuses, empty syringe toss on/off, refill time.

## License
MIT. All art, models, sounds and code are original (see THIRD_PARTY_NOTICES in the jar).

---

# Syrette (베타)

**마인크래프트 1.21.1(NeoForge)용 자가주사기·의약품 모드.**

> 베타(0.9.x): 제작법과 수치는 아직 정해지지 않았고 바뀔 수 있어요.

## 기능
- **주사기 34종**(티어 4단계) — 21종은 Syrette만 있으면 되고, 나머지는 그 모드가 있을 때만 켜져요(없으면 숨고 제작법도 안 생겨요)
  - 2티어: 응급 · 해독 · 지구력(Farmer's Delight 없으면 포만) · 채굴 · 돌고래 · 백신(The Hordes) · 지혈 · 경량화 · 등반(More Potion Effects) · 내한 · 내열(Cold Sweat)
  - 3티어: 진통제 · 자극제 · 정화 · 강심 · 보호막 · 경험치 증폭 · 고급 채굴 · 전달체 · 행운 · 마나(Iron's Spells) · 회피 · 진정 · 은신 · 괴력 · 조준(More Potion Effects)
  - 4티어: 전투 · 고급 자극제 · 광폭화 · 집중 · 저항 · 고급 경험치 증폭 · 중장갑(More Potion Effects)
  - 5티어: 재생
  - 설명칸에 효과가 숫자로 나와요
- **포션 → 주사기**: 빈 주사기 + 이로운 바닐라 포션 = 같은 효과·시간의 주사기(병은 돌려받음). 효과가 정식 주사기에 이미 있는 포션은 안 써요
- **주사기 케이스**: 6칸·9칸, 칸당 16개. **H 꾹** → 원형 휠로 인벤토리를 안 열고 바로 주사(휠 칸 위치 = 케이스 칸 위치). **Curios** 전용 칸(선택)
- **주사 애니메이션**: 1인칭·3인칭, Blockbench로 제작(Player Animator 필요, 없으면 기본 동작). 주사가 끝나면 빈 주사기를 버리고, 더 들고 있으면 잠시 뒤 새로 꺼냄
- 다른 모드·스킬트리용 속성: `syrette:use_speed`
- 플레이어 태그로 제작을 해금하는 표(기본 꺼짐)

## 선택 모드
| 모드 | 추가되는 것 |
|---|---|
| Curios API | 케이스 전용 칸 |
| Player Animator | Blockbench 주사 애니메이션 |
| JEI | 포션마다 주사기 제작법 표시 |
| Iron's Spells 'n Spellbooks | 마나 주사 |
| More Potion Effects | 주사기 9종(지혈·경량화·등반·회피·진정·은신·괴력·조준·중장갑) |
| Cold Sweat | 내한·내열 주사 |
| The Hordes | 백신 주사(감염 면역) |
| Farmer's Delight | 지구력 주사(3분 배고픔 안 닳음), 없으면 포만 주사 |
| Thirst Was Reclaimed | 지구력·포만 주사에 갈증 억제 |
| TaCZ + Gunsmith Lib | 집중: 총 반동 감소 · 고급 자극제: 재장전 빨라짐 |

## 설정
`config/syrette.properties` — 해금 태그 접두사(비우면 전부 열림), 효과 이름 키워드, 포션 주사기 허용·차단 포션, 총 보너스, 빈 주사기 버리기 켜기/끄기, 다시 꺼내는 시간.

## 라이선스
MIT. 그림·모델·소리·코드는 모두 직접 만든 것(jar 안 THIRD_PARTY_NOTICES).
