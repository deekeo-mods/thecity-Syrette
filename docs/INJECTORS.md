# Syrette injectors (0.9.12)

All 32 injectors are made at the **Injector Bench** (syringe + up to 3 ingredients). All 32 injectors and what they do. Numbers are from the game's tooltips. **Beta: numbers and recipes may still change.**

**Needs** = the injector only turns on when that mod is installed. Without it the injector is hidden from the creative tab and JEI, has no recipe, and cannot be used. "—" = works with Syrette alone.

Use time: tier 2 = 0.8 s, tier 3 = 1 s, tier 4 = 1.2 s, tier 5 = 1.4 s (First Aid = 0.3 s).

[한국어는 아래에 있어요](#syrette-주사기-092)

## Tier 2
| Injector | Effect | Needs |
|---|---|---|
| First Aid | Heals 6 health now (3 hearts), removes bleeding. Used in 0.3 s | — |
| Antidote | Removes Poison and Hunger at once, and other mods' poison-type effects (venom, corrosion, etc.) | — |
| Endurance | 10 min: hunger does not go down (except while healing from saturation) — gives Farmer's Delight Nourishment | Farmer's Delight (without it, this becomes Satiety) |
| Satiety | Fills hunger instantly (Saturation) | — (replaces Endurance when Farmer's Delight is missing) |
| Mining | 15 min: Haste I (faster mining) | — |
| Dolphin | 15 min: Dolphin's Grace (faster swimming) | — |
| Vaccine | 10 min: immune to The Hordes infection | The Hordes |
| Hemostatic | 5 min: immune to bleeding (any mod's bleeding effect), clears current bleeding | — |
| Light Load | 5 min: movement speed +20% / armor −2, armor toughness −2 | — |
| Climbing | 5 min: hold jump against a wall to climb, sneak to hold on | — |

With **Thirst Was Reclaimed**, Endurance and Satiety also stop thirst for 10 min.

## Tier 3
| Injector | Effect | Needs |
|---|---|---|
| Painkiller | 2 min: damage taken −20%, knockback resistance +100%, no screen shake when hit | — |
| Stimulant | 1 min: movement speed +20%, attack speed +15% | — |
| Cleansing | Removes infection effects and every harmful effect | — |
| Heart Tonic | 15 min: healing received +25% | — |
| Shield | 3 min: every 5 s, refills yellow hearts (Absorption) up to 2 hearts | — |
| XP Boost | 15 min: experience gained +50% | — |
| Advanced Mining | 15 min: Haste II (faster mining) | — |
| Conduit | 15 min: Conduit Power (water breathing, vision, mining) | — |
| Luck | 15 min: Luck (better chest and fishing loot) | — |
| Mana | 1 min: mana regeneration +300% | Iron's Spells 'n Spellbooks |
| Evasion | 3 min: 15% chance to dodge an attack | — |
| Calming | Frayed's tension reliever: tension drops sharply and rises slowly for 5 min | Frayed |
| Stealth | 2 min: mobs ignore you until you attack them | — |
| Brute Force | 5 min: melee damage +25% | — |
| Marksman | 5 min: projectile damage (bullets, arrows) +25% | — |

## Tier 4
| Injector | Effect | Needs |
|---|---|---|
| Combat | Heals 12 health now (6 hearts), removes bleeding, 10 s Resistance I (damage taken −20%) | — |
| Strong Stimulant | 1 min: movement speed +40%, attack speed +30%, gun reload speed +25%* | — (*reload needs TaCZ + Gunsmith Lib) |
| Berserk | 1 min: melee damage +40% / armor −50% | — |
| Focus | 5 min: projectile damage +20%, gun recoil −25%* / view zooms in 15% | — (*recoil needs TaCZ + Gunsmith Lib) |
| Resistance | 5 min: Resistance II (damage taken −40%) | — |
| Advanced XP Boost | 15 min: experience gained +100% | — |
| Heavy Armor | 5 min: armor +3, armor toughness +3 / movement speed −20% | — |

## Tier 5
| Injector | Effect | Needs |
|---|---|---|
| Regeneration | Heals 8 health now (4 hearts), then 1 min Regeneration II | — |

## Potion injectors
At the bench (Syringe tab, or the Craft tab): empty syringe + a beneficial **vanilla** potion = an injector with the same effects and duration (the bottle is returned). Potions whose effect already has its own injector (Haste, Resistance, Absorption, Dolphin's Grace, Conduit Power, Luck) and harmful potions are not used. Config: `potion_injector_allowed_mods`, `potion_injector_blocked_effects`.

Focus and Marksman add up: +45% projectile damage with both.

Evasion chance: config `evasion_chance` (default 0.15).

Bug reports and ideas are always welcome.

---

# Syrette 주사기 (0.9.12)

주사기 32종과 효과. 전부 **주사기 조제대**에서 만들어요(주사기 + 재료 3개까지). 숫자는 게임 설명칸과 같아요. **베타: 숫자와 제작법은 바뀔 수 있어요.**

**필요한 모드** = 그 모드가 있어야 켜져요. 없으면 크리에이티브 탭·JEI에 안 보이고, 제작법도 없고, 쓸 수도 없어요. "—" = Syrette만 있으면 돼요.

주사 시간: 2티어 0.8초, 3티어 1초, 4티어 1.2초, 5티어 1.4초 (응급 주사 0.3초).

## 2티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 응급 주사 | 즉시 체력 +6(하트 3칸), 출혈 효과 제거. 0.3초 만에 놓음 | — |
| 해독 주사 | 독·허기(썩은 고기) 즉시 제거, 다른 모드의 독 계열 효과도 제거(맹독·부식 등) | — |
| 지구력 주사 | 10분 동안 배고픔이 닳지 않음(포화로 체력이 찰 때만 닳음) — Farmer's Delight 영양 만점 버프로 줌 | Farmer's Delight (없으면 포만 주사로 바뀜) |
| 포만 주사 | 배고픔 즉시 꽉 채움(포화) | — (Farmer's Delight가 없을 때 지구력 대신) |
| 채굴 주사 | 15분 동안 성급함 I(채굴 빨라짐) | — |
| 돌고래 주사 | 15분 동안 돌고래의 우아함(수영 빨라짐) | — |
| 백신 주사 | 10분 동안 The Hordes 감염 면역 | The Hordes |
| 지혈 주사 | 5분 동안 출혈 면역(어느 모드의 출혈이든), 걸려 있던 출혈도 지움 | — |
| 경량화 주사 | 5분 동안 이동 속도 +20% / 방어력 −2, 방어 강도 −2 | — |
| 등반 주사 | 5분 동안 벽에 붙어 점프 키를 누르면 올라감, 웅크리면 붙어 있음 | — |

**Thirst Was Reclaimed**가 있으면 지구력·포만 주사가 10분 동안 갈증도 막아요(갈증 억제).

## 3티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 진통제 주사 | 2분 동안 받는 피해 −20%, 넉백 저항 +100%, 맞아도 화면이 안 흔들림 | — |
| 자극제 주사 | 1분 동안 이동 속도 +20%, 공격 속도 +15% | — |
| 정화 주사 | 감염 효과와 해로운 효과 전부 제거 | — |
| 강심 주사 | 15분 동안 받는 회복량 +25% | — |
| 보호막 주사 | 3분 동안 5초마다 노란 하트(흡수)를 2칸까지 다시 채움 | — |
| 경험치 증폭 주사 | 15분 동안 얻는 경험치 +50% | — |
| 고급 채굴 주사 | 15분 동안 성급함 II(채굴 빨라짐) | — |
| 전달체 주사 | 15분 동안 전달체의 힘(물속 숨·시야·채굴) | — |
| 행운 주사 | 15분 동안 행운(상자·낚시 전리품이 좋아짐) | — |
| 마나 주사 | 1분 동안 마나 회복 +300% | Iron's Spells 'n Spellbooks |
| 회피 주사 | 3분 동안 공격을 15% 확률로 피함 | — |
| 진정 주사 | Frayed 긴장 완화제: 긴장이 바로 크게 내려가고 5분 동안 잘 안 오름 | Frayed |
| 은신 주사 | 2분 동안 내가 먼저 공격하기 전까지 몹이 무시함 | — |
| 괴력 주사 | 5분 동안 근접 피해 +25% | — |
| 조준 주사 | 5분 동안 투사체(총알·화살) 피해 +25% | — |

## 4티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 전투 주사 | 즉시 체력 +12(하트 6칸), 출혈 효과 제거, 10초 동안 저항 I(받는 피해 −20%) | — |
| 고급 자극제 주사 | 1분 동안 이동 속도 +40%, 공격 속도 +30%, 총 재장전 속도 +25%* | — (*재장전은 TaCZ + Gunsmith Lib 필요) |
| 광폭화 주사 | 1분 동안 근접 피해 +40% / 방어력 −50% | — |
| 집중 주사 | 5분 동안 투사체 피해 +20%, 총 반동 −25%* / 시야 15% 당겨짐(좁아짐) | — (*반동은 TaCZ + Gunsmith Lib 필요) |
| 저항 주사 | 5분 동안 저항 II(받는 피해 −40%) | — |
| 고급 경험치 증폭 주사 | 15분 동안 얻는 경험치 +100% | — |
| 중장갑 주사 | 5분 동안 방어력 +3, 방어 강도 +3 / 이동 속도 −20% | — |

## 5티어
| 주사기 | 효과 | 필요한 모드 |
|---|---|---|
| 재생 주사 | 즉시 체력 +8(하트 4칸), 이어서 1분 동안 재생 II | — |

## 포션 주사기
조제대(주사기 탭 또는 조제 탭)에서 빈 주사기 + 이로운 **바닐라** 포션 = 같은 효과·시간의 주사기(병은 돌려받음). 효과가 정식 주사기에 이미 있는 포션(성급함·저항·흡수·돌고래의 우아함·전달체의 힘·행운)과 해로운 포션은 안 돼요. 설정: `potion_injector_allowed_mods`, `potion_injector_blocked_effects`.

집중과 조준을 같이 쓰면 더해져서 투사체 피해 +45%예요.

회피 확률: 설정 `evasion_chance`(기본 0.15).

버그나 아이디어 제보 바랍니다.
