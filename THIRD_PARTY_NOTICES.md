
## First Person PAL Expansion (RazorPlay01) — MIT
- https://github.com/RazorPlay01/First-Person-PAL-Expansion
- `src/syrette/client/FpAnim.java`: 1인칭 팔 그리는 순서와 숫자(카메라 기준점 0.52/0.72, 팔·아이템 피벗 ±6/6/6, 팔 모양 배율 0.67/1.33/0.67와 이동, 회전 순서 Z→Y→X, 파일의 X·Y 거울 부호)를 그 모드의 `FpArmRenderUtil`·`FpArmRendererMixin`에 맞춤(코드를 그대로 옮긴 것이 아니라 같은 계산을 다시 씀).
- `tools/blockbench/fp/pal_fp_camera.js`(Blockbench 1인칭 카메라 플러그인), `tools/blockbench/fp/syrette_fp_arms.bbmodel`(그 모드의 `player_arms_import.bbmodel`에 주사기 모양·시작 애니메이션을 더한 것) — 만들 때 쓰는 도구, jar에는 안 들어감.

Copyright (c) 2025 murder_spagurder
Copyright (c) 2025 rotgruengelb, and stonecutter-mod-template contributors
(MIT 전문: tools/blockbench/fp/LICENSE-fp_pal.txt)
