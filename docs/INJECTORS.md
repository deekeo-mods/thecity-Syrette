# Syrette injectors (0.9.1)

All 34 injectors and what they do. Numbers are from the game's tooltips. **Beta: numbers and recipes may still change.**

**Needs** = the injector only turns on when that mod is installed. Without it the injector is hidden from the creative tab and JEI, has no recipe, and cannot be used. "—" = works with Syrette alone.

Use time: tier 2 = 0.8 s, tier 3 = 1 s, tier 4 = 1.2 s, tier 5 = 1.4 s (First Aid = 0.3 s).

[한국어는 아래에 있어요](#syrette-주사기-091)

## Tier 2
| Injector | Effect | Needs |
|---|---|---|
| First Aid | Heals 6 health now (3 hearts), removes bleeding. Used in 0.3 s | — |
| Antidote | Removes Poison and Hunger at once, and other mods' poison-type effects (venom, corrosion, etc.) | — |
| Endurance | 3 min: hunger does not go down (except while healing from saturation) — gives Farmer's Delight Nourishment | Farmer's Delight (without it, this becomes Satiety) |
| Satiety | Fills hunger instantly (Saturation) | — (replaces Endurance when Farmer's Delight is missing) |
| Mining | 8 min: Haste I (faster mining) | — |
| Dolphin | 8 min: Dolphin's Grace (faster swimming) | — |
| Vaccine | 5 min: immune to The Hordes infection | The Hordes |
| Hemostatic | 3 min: bleeding is 1 level weaker (level I bleeding is fully blocked) | More Potion Effects |
| Light Load | 3 min: movement speed +20% / armor −2, armor toughness −2 | More Potion Effects |
| Climbing | 2 min: climb walls like a spider | More Potion Effects |
| Warming | 5 min: in the cold, body temperature is pulled toward comfortable (Warmth X); a cold body warms back 25% of the way to normal every second | Cold Sweat |
| Cooling | 5 min: in the heat, body temperature is pulled toward comfortable (Frigidness X); a hot body cools back 25% of the way to normal every second | Cold Sweat |

With **Thirst Was Reclaimed**, Endurance and Satiety also stop thirst for 3 min.

## Tier 3
| Injector | Effect | Needs |
|---|---|---|
| Painkiller | 45 s: damage taken −20%, knockback resistance +100%, no screen shake when hit | — |
| Stimulant | 30 s: movement speed +20%, attack speed +15% | — |
| Cleansing | Removes infection effects and every harmful effect | — |
| Heart Tonic | 12 min: healing received +25% | — |
| Shield | 2 min: every 5 s, refills yellow hearts (Absorption) up to 2 hearts | — |
| XP Boost | 8 min: experience gained +50% | — |
| Advanced Mining | 8 min: Haste II (faster mining) | — |
| Conduit | 8 min: Conduit Power (water breathing, vision, mining) | — |
| Luck | 8 min: Luck (better chest and fishing loot) | — |
| Mana | 20 s: mana regeneration +300% | Iron's Spells 'n Spellbooks |
| Evasion | 1 min 30 s: 4% chance to dodge an attack | More Potion Effects |
| Calming | 3 min: no screen shake, immune to fear | More Potion Effects |
| Stealth | 1 min: mobs ignore you until you attack them | More Potion Effects |
| Brute Force | 3 min: melee damage +25% | More Potion Effects |
| Marksman | 3 min: projectile damage (bullets, arrows) +25% | More Potion Effects |

## Tier 4
| Injector | Effect | Needs |
|---|---|---|
| Combat | Heals 10 health now (5 hearts), removes bleeding, 10 s Resistance I (damage taken −20%) | — |
| Strong Stimulant | 40 s: movement speed +40%, attack speed +30%, gun reload speed +25%* | — (*reload needs TaCZ + Gunsmith Lib) |
| Berserk | 20 s: melee damage +40% / armor −50% | — |
| Focus | 30 s: projectile damage +20%, gun recoil −25%* / view zooms in 15% | — (*recoil needs TaCZ + Gunsmith Lib) |
| Resistance | 5 min: Resistance II (damage taken −40%) | — |
| Advanced XP Boost | 8 min: experience gained +100% | — |
| Heavy Armor | 3 min: armor +3, armor toughness +3 / movement speed −20% | More Potion Effects |

## Tier 5
| Injector | Effect | Needs |
|---|---|---|
| Regeneration | Heals 8 health now (4 hearts), then 1 min Regeneration II | — |

## Potion injectors
Empty syringe + a beneficial **vanilla** potion = an injector with the same effects and duration (the bottle is returned). Potions whose effect already has its own injector (Haste, Resistance, Absorption, Dolphin's Grace, Conduit Power, Luck) and harmful potions are not used. Config: `potion_injector_allowed_mods`, `potion_injector_blocked_effects`.

Evasion, Brute Force and Marksman numbers come from More Potion Effects' own config, so they change if you change that config.

Found a bug or have an idea? Open an issue on [GitHub](https://github.com/deekeo-mods/thecity-Syrette/issues) any time.

---

# Syrette 주사기 (0.9.1)

주사기 34종과 효과. 숫자는 게임 설명칸과 같아요. **베타: 숫자와 제작법은 바뀔 수 있어요.**

**필요한 모드** = 그 모드가 있어야 켜져요. 없으면 크리에이티브 탭·JEI에 안 보이고, 제작법도 없고, 쓸 수도 없어요. "—" = Syrette만 있으면 돼요.

주사 시간: 2티어 0.8초, 3티어 1초, 4티어 1.2초, 5티어 1.4초 (응급 주사 0.3초).

## 2티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 응급 주사 | 즉시 체력 +6(하트 3칸), 출혈 효과 제거. 0.3초 만에 놓음 | — |
| 해독 주사 | 독·허기(썩은 고기) 즉시 제거, 다른 모드의 독 계열 효과도 제거(맹독·부식 등) | — |
| 지구력 주사 | 3분 동안 배고픔이 닳지 않음(포화로 체력이 찰 때만 닳음) — Farmer's Delight 영양 만점 버프로 줌 | Farmer's Delight (없으면 포만 주사로 바뀜) |
| 포만 주사 | 배고픔 즉시 꽉 채움(포화) | — (Farmer's Delight가 없을 때 지구력 대신) |
| 채굴 주사 | 8분 동안 성급함 I(채굴 빨라짐) | — |
| 돌고래 주사 | 8분 동안 돌고래의 우아함(수영 빨라짐) | — |
| 백신 주사 | 5분 동안 The Hordes 감염 면역 | The Hordes |
| 지혈 주사 | 3분 동안 출혈 1단계 약화(I단계 출혈은 완전히 막음) | More Potion Effects |
| 경량화 주사 | 3분 동안 이동 속도 +20% / 방어력 −2, 방어 강도 −2 | More Potion Effects |
| 등반 주사 | 2분 동안 거미처럼 벽을 탐 | More Potion Effects |
| 내한 주사 | 5분 동안 추운 곳에서 체온이 편한 온도 쪽으로 당겨짐(따뜻함 X), 몸이 차가우면 1초마다 정상 체온 쪽으로 25%씩 돌아옴 | Cold Sweat |
| 내열 주사 | 5분 동안 더운 곳에서 체온이 편한 온도 쪽으로 당겨짐(시원함 X), 몸이 뜨거우면 1초마다 정상 체온 쪽으로 25%씩 돌아옴 | Cold Sweat |

**Thirst Was Reclaimed**가 있으면 지구력·포만 주사가 3분 동안 갈증도 막아요(갈증 억제).

## 3티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 진통제 주사 | 45초 동안 받는 피해 −20%, 넉백 저항 +100%, 맞아도 화면이 안 흔들림 | — |
| 자극제 주사 | 30초 동안 이동 속도 +20%, 공격 속도 +15% | — |
| 정화 주사 | 감염 효과와 해로운 효과 전부 제거 | — |
| 강심 주사 | 12분 동안 받는 회복량 +25% | — |
| 보호막 주사 | 2분 동안 5초마다 노란 하트(흡수)를 2칸까지 다시 채움 | — |
| 경험치 증폭 주사 | 8분 동안 얻는 경험치 +50% | — |
| 고급 채굴 주사 | 8분 동안 성급함 II(채굴 빨라짐) | — |
| 전달체 주사 | 8분 동안 전달체의 힘(물속 숨·시야·채굴) | — |
| 행운 주사 | 8분 동안 행운(상자·낚시 전리품이 좋아짐) | — |
| 마나 주사 | 20초 동안 마나 회복 +300% | Iron's Spells 'n Spellbooks |
| 회피 주사 | 1분 30초 동안 공격을 4% 확률로 피함 | More Potion Effects |
| 진정 주사 | 3분 동안 화면 흔들림 없음, 공포 면역 | More Potion Effects |
| 은신 주사 | 1분 동안 내가 먼저 공격하기 전까지 몹이 무시함 | More Potion Effects |
| 괴력 주사 | 3분 동안 근접 피해 +25% | More Potion Effects |
| 조준 주사 | 3분 동안 투사체(총알·화살) 피해 +25% | More Potion Effects |

## 4티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 전투 주사 | 즉시 체력 +10(하트 5칸), 출혈 효과 제거, 10초 동안 저항 I(받는 피해 −20%) | — |
| 고급 자극제 주사 | 40초 동안 이동 속도 +40%, 공격 속도 +30%, 총 재장전 속도 +25%* | — (*재장전은 TaCZ + Gunsmith Lib 필요) |
| 광폭화 주사 | 20초 동안 근접 피해 +40% / 방어력 −50% | — |
| 집중 주사 | 30초 동안 투사체 피해 +20%, 총 반동 −25%* / 시야 15% 당겨짐(좁아짐) | — (*반동은 TaCZ + Gunsmith Lib 필요) |
| 저항 주사 | 5분 동안 저항 II(받는 피해 −40%) | — |
| 고급 경험치 증폭 주사 | 8분 동안 얻는 경험치 +100% | — |
| 중장갑 주사 | 3분 동안 방어력 +3, 방어 강도 +3 / 이동 속도 −20% | More Potion Effects |

## 5티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 재생 주사 | 즉시 체력 +8(하트 4칸), 이어서 1분 동안 재생 II | — |

## 포션 주사기
빈 주사기 + 이로운 **바닐라** 포션 = 같은 효과·시간의 주사기(병은 돌려받음). 효과가 정식 주사기에 이미 있는 포션(성급함·저항·흡수·돌고래의 우아함·전달체의 힘·행운)과 해로운 포션은 안 돼요. 설정: `potion_injector_allowed_mods`, `potion_injector_blocked_effects`.

회피·괴력·조준 숫자는 More Potion Effects 설정값을 그대로 읽어서, 그 설정을 바꾸면 같이 바뀌어요.

버그나 좋은 아이디어가 있으면 언제든 [GitHub](https://github.com/deekeo-mods/thecity-Syrette/issues)에 남겨 주세요.
