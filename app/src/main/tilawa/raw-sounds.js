// The build adds this to the script of Tilawa (see build.gradle). It passes on which letters were heard, and how
// surely, because Tilawa itself only reports a part of the mistakes between letters that sound alike.
// TilawaRecitationEngine reads it: a "checker" event with the class "heard_letters", and in "observed" a list with
// the letters that each sound could be. The state is "confirmed" for the last one.
Tilawa = ((engine) => {
  const INVENTORY = "tilawa-hafs-v6-45";
  const SOUNDS = "ءهعحغخقكجشيضلɫرʀنمتدطسزصثذظفبوŋɱaiuāīū§QTBJD";
  const VOWELS = "aiuāīū§";
  const KEPT_FRAMES = 100;

  function createReader() {
    const frames = new Map();
    const readFrames = ({ k, startFrame, nFrames, ids, probs }) => {
      for (let i = 0; i < nFrames; i++) {
        const chances = [];
        for (let j = i * k; j < (i + 1) * k; j++) if (ids[j] > 0) chances.push([SOUNDS[ids[j] - 1], probs[j]]);
        frames.set(startFrame + i, chances);
        frames.delete(startFrame + i - KEPT_FRAMES);
      }
    };
    const readLetter = ({ p, start, end, conf }) => {
      const chances = { [p]: conf };
      for (let frame = start; frame <= end; frame++) {
        for (const [sound, chance] of frames.get(frame) ?? []) {
          if (chance > (chances[sound] ?? 0.01)) chances[sound] = Math.round(chance * 1000) / 1000;
        }
      }
      return chances;
    };
    return (evidence) => {
      const parts = evidence.filter(({ inventory }) => inventory === INVENTORY);
      for (const { posteriors } of parts) if (posteriors) readFrames(posteriors);
      return parts.flatMap(({ phonemes }) => phonemes).filter(({ p }) => !VOWELS.includes(p)).map(readLetter);
    };
  }

  function withLetters(session) {
    const listeners = [];
    const read = createReader();
    let count = 0;
    let isEnded = false;
    const passOn = (isLast) => {
      if (isEnded) return;
      isEnded = isLast;
      // Taken out, so that a long recitation does not fill the memory.
      const letters = read(session.evidence().splice(0));
      if (letters.length === 0 && !isLast) return;
      const event = {
        type: "checker", v: 1, id: `letters-${++count}`, timeMs: session.now(),
        state: isLast ? "confirmed" : "suspected",
        errorClass: "heard_letters", location: { surah: 1, ayah: 1, word: 1 },
        expected: "", observed: JSON.stringify(letters), confidence: 1, occurrence: 1,
      };
      for (const listener of listeners) listener(event);
    };
    return Object.create(session, {
      subscribe: { value: (listener) => (listeners.push(listener), session.subscribe(listener)) },
      pushAudio: { value: (...audio) => session.pushAudio(...audio).then((events) => (passOn(false), events)) },
      // The app stops listening for events at this moment.
      onEnded: { value: (action) => session.onEnded(() => (passOn(true), action())) },
    });
  }

  const create = async (options, host) => {
    const tilawa = await engine.create(options, host);
    if (!options.recordEvidence) return tilawa;
    return Object.create(tilawa, {
      startMemorization: { value: (passage, policy) => withLetters(tilawa.startMemorization(passage, policy)) },
      startFreeRecitation: { value: (policy) => withLetters(tilawa.startFreeRecitation(policy)) },
    });
  };
  return Object.create(engine, { create: { value: create } });
})(Tilawa);
