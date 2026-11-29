"""Prepare the team's music and effects for JavaFX. Pass an FFmpeg executable."""
import argparse
import pathlib
import subprocess

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("ffmpeg")
args = parser.parse_args()
root = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/audio"

for source in sorted((root / "mainGame").rglob("*")):
    if not source.is_file() or source.suffix.lower() not in {".mp3", ".wav", ".ogg"}:
        continue
    if source.suffix == ".wav" and (source.with_suffix(".mp3").exists() or source.with_suffix(".ogg").exists()):
        continue
    destination = root / "playback" / source.relative_to(root / "mainGame").with_suffix(".wav")
    destination.parent.mkdir(parents=True, exist_ok=True)
    name = source.stem
    seconds = 1.4
    if name.startswith("step_") or name == "parasite_slither":
        seconds = 0.16
    elif name == "preview_tick" or name.startswith("ui_"):
        seconds = 0.12
    elif name.startswith("hit_") or name == "attack_melee_swing":
        seconds = 0.45
    elif "stinger" in name:
        seconds = 3.0
    fade = min(0.04, seconds / 4)
    filters = (f"silenceremove=start_periods=1:start_threshold=-45dB,"
               f"atrim=duration={seconds},afade=t=in:d=0.005,"
               f"afade=t=out:st={seconds-fade}:d={fade}")
    subprocess.run([args.ffmpeg, "-v", "error", "-y", "-i", str(source),
                    "-af", filters, "-ac", "1", "-ar", "44100", "-c:a", "pcm_s16le",
                    str(destination)], check=True)
    print(destination.relative_to(root))

for source in sorted((root / "background").glob("*.mp3")):
    destination = root / "playback/background" / source.name
    destination.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run([args.ffmpeg, "-v", "error", "-y", "-i", str(source),
                    "-map_metadata", "-1", "-c:a", "libmp3lame", "-q:a", "4",
                    "-id3v2_version", "3", str(destination)], check=True)
    print(destination.relative_to(root))
