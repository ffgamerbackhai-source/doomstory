# Doom Story (Minecraft 1.20.1 Forge + GeckoLib) - version 0.4.0

## Jar banana (GitHub)
Saari files repo mein upload karo. Actions > Build mod > Artifacts > doomstory-jar.

## Game
1. `mods` folder se PURANI doomstory-0.1.0.jar delete karo.
2. doomstory-0.4.0.jar aur GeckoLib (Forge 1.20.1) daalo.
3. Nayi Superflat Creative world, cheats ON. Render Distance 16.
4. NORTH ki taraf dekho aur `/doom build` (ghar, mahal; mahal 400 block door east mein banega)
5. `/doom play` - poori kahani ek saath

## Commands
| Command | Kaam |
|---|---|
| /doom build | set banata aur save karta hai |
| /doom play | scene 1 se 6 tak |
| /doom scene 1..6 | koi ek scene (retake) |
| /doom next | agla scene |
| /doom reset | sab wapas |
| /doom save | ghar/mahal mein apni tabdeeli save (pehle /doom reset) |
| /doom camera false | cinematic camera band |

Scenes: 1 Hook, 2 Pehli mulaqat, 3 Naukri + statue, 4 TNT / murghiyan / cake, 5 Final fight, 6 Ending.

## Apni awaaz
doomstory-voice-pack.zip ko `resourcepacks/doomstory-voice` folder mein extract karo.
`assets/doomstory/sounds/voice/` ki files apni recording (OGG Vorbis, mono) se replace karo.
s3_line2.ogg = scene 3, line 2 (lines ki list: Script.java). Cake music: sounds/music/emotional.ogg.
Line kitni der rahe: config/doomstory-common.toml.
Recording ke waqt F1 mat dabana, subtitles chhup jate hain.

## 0.4.0 mein naya
- V dabao: cinematic camera / apna POV (scene ke beech mein bhi). /doom camera true|false bhi chalta hai.
- Aap ke subtitles band hain. /doom mysubtitles true se wapas.
- Scene 3: statue khud banao (peele nishan ke andar, chehra SOUTH), phir /doom done.
  /doom done dobara = explosion ka retake. /doom statue clear = jagah khali.
- Nayi world banao (purani world mein purana mahal ghar ke paas reh jayega).

## 0.4.0 mein naya
- Mahal aur statue ki jagah zameen ke level par banti hai.
- /doom build aur scene 1 par 64 dirt.
- Scene khud teleport nahi karte (sirf scene 3 ka portal aap ko mahal le jata hai).
  Scene 4/5 mahal par, 1/2/3/6 ghar par shuru hote hain. Door ho to scene aap ka intezar karta hai.
  Marzi ho to: /doom tp mahal  ya  /doom tp ghar
- Scene 4: cake khud rakho (mahal ke farsh par), phir /doom done. Murghiyan summon nahi hoti.
- Scene 5: neela portal, police villagers, kiraye wala jhagra. Nayi voice files: s5_line6, 7, 8.

## 0.5.0 mein naya
- Blast ke baad aap cake ka wada karte hain, Doom "theek hai" keh kar portal se chala jata hai.
  Aap cake rakhte hain, /doom done, Doom wapas aata hai aur trap mein girta hai.
- TNT wala plan ab story se alag hai: /doom tnt (chahein to).
- Doom: chamakti aankhein, thora bara qad, hara aura, gussa / soch / hansi animations.
- Nayi voice files: s3_line8, s3_line9, s4_line7.
