#!/usr/bin/env python3
"""Deterministic, independent ORCHID seven-layer vector symbol generator."""
import argparse, hashlib, json, math, pathlib, sys
SEED = "ORCHID-SEVEN-LAYER-SEED-2026-11-28"
VERSION = "1.0.0"
OUTPUT = pathlib.Path("app/src/main/assets/orchid/generated-seven-layer-symbols.v1.json")
LAYERS = {
  "TIME": {
    "family": "spiral-clock",
    "names": [
      "FIRST LIGHT",
      "TIDAL MINUTE",
      "RETURN ARC",
      "SLOW ORBIT",
      "PHASE GATE",
      "DURATION WELL",
      "ECHO HOUR",
      "CYCLE MARK",
      "FUTURE THREAD",
      "PAST THREAD",
      "NOW POINT",
      "TIME WEAVE"
    ],
    "meanings": [
      "A new interval begins",
      "A repeating temporal pulse",
      "A returning sequence",
      "A measured orbit",
      "A transition between phases",
      "A bounded duration",
      "A trace of an earlier moment",
      "A recurring cycle",
      "A path toward a future state",
      "A path toward a prior state",
      "An observed present instant",
      "A woven temporal sequence"
    ]
  },
  "LOTUS": {
    "family": "radial-petal",
    "names": [
      "SEED PETAL",
      "OPENING",
      "UNFURL",
      "WATERLINE",
      "ROOT BLOOM",
      "INNER CALYX",
      "RISING PETAL",
      "SOFT SYMMETRY",
      "SUNWARD",
      "NIGHT BLOOM",
      "CROWN PETAL",
      "LOTUS WHOLE"
    ],
    "meanings": [
      "Potential held at the center",
      "An initial opening",
      "Expansion from a center",
      "A balanced waterline",
      "Growth anchored at origin",
      "An inner structure",
      "A petal lifting outward",
      "Balanced radial form",
      "Orientation toward light",
      "A bloom in quiet",
      "A gathered crown",
      "A complete radial bloom"
    ]
  },
  "STAR": {
    "family": "polyhedral-star",
    "names": [
      "NORTH SPARK",
      "FIVEFOLD",
      "CROSSING LIGHT",
      "ORBIT STAR",
      "TWIN RAY",
      "BEACON",
      "STAR FORGE",
      "POLARIS TRACE",
      "RADIANT KNOT",
      "NOVA MARK",
      "CONSTELLATION",
      "STAR WHOLE"
    ],
    "meanings": [
      "A directional point",
      "A fivefold radiance",
      "Intersecting rays",
      "A star held in orbit",
      "Two paired rays",
      "A guiding beacon",
      "A formed stellar mark",
      "A stable directional trace",
      "A knot of radiance",
      "A sudden expansion",
      "Connected stellar points",
      "A complete star form"
    ]
  },
  "MEMORY": {
    "family": "nested-recall",
    "names": [
      "TRACE SEED",
      "RECALL LOOP",
      "ANCHOR",
      "ECHO CHAMBER",
      "THREAD KEEP",
      "STORY FOLD",
      "IMPRINT",
      "RETURN PATH",
      "LINK MEMORY",
      "RESONANT MARK",
      "ARCHIVE ORBIT",
      "LIVING MEMORY",
      "RETURNING LINK"
    ],
    "meanings": [
      "A first retained trace",
      "A returning recollection",
      "A stable memory anchor",
      "A chamber of echoes",
      "A preserved connection",
      "A folded narrative",
      "A lasting imprint",
      "A path back to a trace",
      "A link between memories",
      "A resonant recollection",
      "An orbit of retained events",
      "Memory that remains connected to change",
      "A repeating return joined by three linked loops"
    ]
  },
  "REASONING": {
    "family": "branching-proof",
    "names": [
      "PREMISE",
      "QUESTION",
      "SPLIT",
      "INFERENCE",
      "EVIDENCE LINK",
      "BRANCH TEST",
      "CONTRADICTION",
      "PROOF PATH",
      "DECISION",
      "CONVERGENCE",
      "VERIFIED STEP",
      "REASONED WHOLE"
    ],
    "meanings": [
      "A starting premise",
      "A point of inquiry",
      "A branching possibility",
      "A derived inference",
      "A connection to evidence",
      "A tested branch",
      "A detected contradiction",
      "A traceable proof path",
      "A selected decision",
      "Branches converging",
      "A validated reasoning step",
      "A complete reasoning structure"
    ]
  },
  "IMAGINATION": {
    "family": "lissajous-dream",
    "names": [
      "SEED IDEA",
      "WAVE DREAM",
      "POSSIBLE FORM",
      "HORIZON",
      "TRANSFORM",
      "FLIGHT PATH",
      "MIRROR WORLD",
      "NEW COMBINATION",
      "WILD ARC",
      "VISION THREAD",
      "INVENTION",
      "IMAGINATION WHOLE"
    ],
    "meanings": [
      "A beginning idea",
      "A moving imagined wave",
      "A possible shape",
      "A distant horizon",
      "A transformed concept",
      "A path of exploration",
      "A reflected possibility",
      "A novel combination",
      "An unconstrained arc",
      "A thread of vision",
      "A newly formed invention",
      "A complete imaginative field"
    ]
  },
  "ETERNAL PROSPERITY": {
    "family": "lemniscate-rise",
    "names": [
      "ROOT OF PLENTY",
      "FIRST GROWTH",
      "GIVING LOOP",
      "RENEWAL",
      "SHARED HARVEST",
      "ABUNDANCE ARC",
      "BALANCE",
      "CONTINUITY",
      "UPWARD CURRENT",
      "EVER-GREEN",
      "PROSPERITY KNOT",
      "ETERNAL WHOLE"
    ],
    "meanings": [
      "A grounded source of flourishing",
      "Growth from a stable root",
      "A reciprocal cycle of giving",
      "Renewal through continuation",
      "A harvest shared across paths",
      "An expanding arc of abundance",
      "A balanced exchange",
      "A continuing beneficial cycle",
      "A rising current of possibility",
      "A flourishing state sustained over time",
      "A connected abundance structure",
      "A unified symbol of enduring prosperity"
    ]
  }
}
def sha(text): return hashlib.sha256(text.encode("utf-8")).hexdigest()
def rnd(v): return max(0, min(1000, int(math.floor(v + 0.5))))
def curve(fn, n=80):
    return [[rnd(x), rnd(y)] for x, y in (fn(i / n) for i in range(n + 1))]
def make_paths(layer, i):
    phase=i*0.1732050807; tau=math.pi*2
    if layer=="TIME":
        return [curve(lambda t: (500+(55+380*t)*math.cos(6*math.pi*t+phase),500+(55+380*t)*math.sin(6*math.pi*t+phase))),
                curve(lambda t: (500+(205+22*math.sin(12*math.pi*t+phase))*math.cos(tau*t),500+(205+22*math.sin(12*math.pi*t+phase))*math.sin(tau*t)),64),
                [[500,500],[500+int(math.floor(150*math.cos(phase)+0.5)),500+int(math.floor(150*math.sin(phase)+0.5))]]]
    if layer=="LOTUS":
        petals=5+(i%4)
        return [curve(lambda t: (500+410*abs(math.cos(petals*tau*t/2+phase))*math.cos(tau*t),500+410*abs(math.cos(petals*tau*t/2+phase))*math.sin(tau*t)),120),
                curve(lambda t: (500+(18+125*t)*math.cos(4*math.pi*t-phase),500+(18+125*t)*math.sin(4*math.pi*t-phase)),48)]
    if layer=="STAR":
        inner=180+(i%4)*28; outer=420; star=[]
        for k in range(21):
            a=-math.pi/2+math.pi*k/10+phase; r=outer if k%2==0 else inner
            star.append([rnd(500+r*math.cos(a)),rnd(500+r*math.sin(a))])
        return [star,curve(lambda t: (500+(235+(i%3)*18)*math.cos(tau*t),500+(235+(i%3)*18)*math.sin(tau*t)),64)]
    if layer=="MEMORY":
        if i == 12:
            return [curve(lambda t: (285+125*math.cos(tau*t),500+125*math.sin(tau*t)),64),
                    curve(lambda t: (500+125*math.cos(tau*t),500+125*math.sin(tau*t)),64),
                    curve(lambda t: (715+125*math.cos(tau*t),500+125*math.sin(tau*t)),64),
                    [[825,500],[920,500],[870,450]], [[920,500],[870,550]]]
        return [curve(lambda t: (500+335*math.cos(tau*t)+45*math.cos(3*tau*t+phase),500+285*math.sin(tau*t)+38*math.sin(4*tau*t-phase)),120),
                curve(lambda t: (500+125*math.cos(2*tau*t+phase),500+105*math.sin(2*tau*t)),72),
                [[500,130],[500,320],[500,500],[500,680],[500,870]]]
    if layer=="REASONING":
        return [[[500,880],[500,700],[500,500],[500,300],[500,120]],[[500,700],[330,590],[180,470]],
                [[500,700],[670,590],[820,470]],[[500,500],[330,390],[180,270]],[[500,500],[670,390],[820,270]],
                [[500,300],[390,210],[320,130]],[[500,300],[610,210],[680,130]]]
    if layer=="IMAGINATION":
        a=3+(i%4); b=2+((i+1)%5)
        return [curve(lambda t: (500+390*math.sin(a*tau*t+phase),500+390*math.sin(b*tau*t)),128),
                curve(lambda t: (500+245*math.sin((a+1)*tau*t-phase),500+205*math.cos((b+1)*tau*t)),96)]
    return [curve(lambda t: (500+370*math.cos(tau*t)/(1+math.sin(tau*t)**2),500+370*math.sin(tau*t)*math.cos(tau*t)/(1+math.sin(tau*t)**2)),128),
            curve(lambda t: (500+(18+265*t)*math.cos(4*tau*t+phase),500-0.62*(18+265*t)*math.sin(4*tau*t+phase)),96),
            curve(lambda t: (500+95*math.cos(tau*t),500+95*math.sin(tau*t)),48)]
def build():
    symbols=[]
    for layer, definition in LAYERS.items():
        for i in range(len(definition["names"])):
            ident=f"ORC-GEN-{layer.replace(' ','-')}-{i+1:03d}"
            params={"family":definition["family"],"variant":i+1,"phaseMilli":int(math.floor(i*173.2050807+0.5)),"seed":SEED}
            paths=make_paths(layer,i)
            spec=f"{SEED}|{ident}|{definition['family']}|{i+1}|{VERSION}"
            symbols.append({"id":ident,"kind":f"generated-{layer.lower().replace(' ','-')}-layer","layer":layer,
                "name":definition["names"][i],"glyph":f"ORC.{layer.replace(' ','-')}.{i+1:03d}",
                "meaning":definition["meanings"][i],"origin":"ORCHID_VECTOR_ENGINE_V1","status":"generated-unreviewed",
                "aliases":[],"keywords":[layer.lower(),definition["names"][i].lower(),definition["meanings"][i].lower()],
                "generatorVersion":VERSION,"seed":SEED,"generationParameters":params,
                "specHash":sha(spec),"contentHash":sha(json.dumps(paths,separators=(",",":"))),"vectorPaths":paths})
    return {"format":"ORCHID_GENERATED_SYMBOLS","schemaVersion":"1.0.0","generatedAt":"2026-11-28",
        "generator":{"name":"ORCHID Independent Vector Symbol Engine","version":VERSION,
        "algorithm":"layer-specific deterministic parametric geometry","seed":SEED,
        "coordinateSystem":"1000x1000 integer vector plane","pathEncoding":"polyline points; integer coordinates 0..1000",
        "sourceCode":"tools/generate_orchid_symbols.py","humanReviewRequired":True},
        "layers":list(LAYERS.keys()),"symbolCount":len(symbols),"symbols":symbols}
def main():
    parser=argparse.ArgumentParser()
    mode=parser.add_mutually_exclusive_group(required=True); mode.add_argument("--write",action="store_true"); mode.add_argument("--check",action="store_true")
    args=parser.parse_args(); expected=build()
    if args.write:
        OUTPUT.parent.mkdir(parents=True,exist_ok=True); OUTPUT.write_text(json.dumps(expected,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
        print(f"WROTE {len(expected['symbols'])} deterministic symbols to {OUTPUT}")
    else:
        if not OUTPUT.exists(): raise SystemExit(f"missing generated asset: {OUTPUT}")
        actual=json.loads(OUTPUT.read_text(encoding="utf-8"))
        if actual!=expected: raise SystemExit("generated symbol asset differs from deterministic generator output")
        print(f"PASS: {len(expected['symbols'])} deterministic symbols; seven layers; provenance hashes verified")
if __name__=="__main__": main()
