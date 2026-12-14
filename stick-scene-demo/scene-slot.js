// gamejj demo scene: a stick figure walks up to the cabinet, pulls the lever, the screen boots and the score ticks.
// Load after runtime/stick.js. Use as <stick-scene scene="skill-slot" play="view"></stick-scene>.
(function () {
  const SC = (window.SCENES = window.SCENES || {});
  const R = window.RIG;
  const { C, E, P, mix, legs, walkSeg, fig, inkFill, rr, ln, text, seg, breathe, pulse, lp, sparks, floatText, circle, lerp } = R;

  // World layout: ground y = 0, up is negative, x = 0 is the centre, keep everything inside ±190 and above y = -185.
  const BOX = { x: 16, y: -128, w: 112, h: 128 };
  const MARQ = { x: 26, y: -122, w: 92, h: 17 };
  const SCR = { x: 30, y: -100, w: 84, h: 46 };
  const PIV = [12, -56], LLEN = 32;
  const BULBS = [44, 72, 100];
  const HOME = -110, AT = -26;
  const DUR = 6.4;

  // k = 0 is the lever resting up, k = 1 is pulled down toward the figure.
  function knobPos(k) {
    const a = ((240 - 34 * k) * Math.PI) / 180;
    return [PIV[0] + LLEN * Math.cos(a), PIV[1] + LLEN * Math.sin(a)];
  }

  function cabinet(g, onK, scoreK, t) {
    rr(g, BOX.x, BOX.y, BOX.w, BOX.h, 9);
    inkFill(g, C.paper, 1.9);
    // marquee
    rr(g, MARQ.x, MARQ.y, MARQ.w, MARQ.h, 5);
    inkFill(g, onK > 0.5 ? C.butterSoft : C.chip, 1.3);
    text(g, 'gamejj', MARQ.x + MARQ.w / 2, MARQ.y + 12, 9, C.umber);
    // screen
    rr(g, SCR.x, SCR.y, SCR.w, SCR.h, 5);
    inkFill(g, onK > 0.02 ? C.ink : C.sky, 1.6);
    if (onK > 0.02) {
      g.save();
      g.globalAlpha *= onK;
      // a paddle and ball, plus a score line
      const bx = SCR.x + 12 + ((Math.sin(t * 1.6) * 0.5 + 0.5) * (SCR.w - 34));
      const by = SCR.y + 16 + Math.abs(Math.sin(t * 2.4)) * (SCR.h - 30);
      rr(g, SCR.x + 14, SCR.y + SCR.h - 9, 18, 3.6, 1.8);
      inkFill(g, C.paper, 1.1, C.paper);
      circle(g, bx, by, 3.1);
      inkFill(g, C.butter, 1.1, C.butterHi);
      text(g, 'SCORE ' + Math.round(lerp(0, 1200, scoreK)), SCR.x + 10, SCR.y + 14, 8, C.paper, 'left');
      g.restore();
    }
    // bulbs blink on once the machine answers
    for (let i = 0; i < BULBS.length; i++) {
      const lit = onK > 0.3 && pulse(t, 1.1, i * 0.3, 0.6) > 0.35;
      circle(g, BULBS[i], -34, 4.6);
      inkFill(g, lit ? C.butter : C.paper, 1.4, lit ? C.amber : C.faint);
    }
    ln(g, BOX.x + 8, -22, BOX.x + BOX.w - 8, -22, 1.2, C.faint);
  }

  function lever(g, k) {
    const kn = knobPos(k);
    ln(g, PIV[0], PIV[1], kn[0], kn[1], 3.4, C.wood);
    circle(g, PIV[0], PIV[1], 3.2);
    inkFill(g, C.steel, 1.3);
    circle(g, kn[0], kn[1], 5.4);
    inkFill(g, C.red, 1.5, C.redInk);
  }

  SC['skill-slot'] = {
    dur: DUR,
    width: 380,
    label: 'A stick figure pulls the lever on a game cabinet; the screen lights up and the score counts up.',
    draw(g, S) {
      const T = S.on ? S.u * this.dur : -1;
      const t = S.t;
      let x = HOME, gait = { ph: 0, amp: 0 };
      let pose = breathe(P({ hF: [12, -60], hB: [-4, -52] }), t);
      let leverK = 0, onK = 0, scoreK = 0, cheer = 0, sparkK = 0, plusK = 0;

      if (T < 0) {
        // idle: breathing, a glance at the cabinet, a chin scratch every few seconds
        pose = mix(pose, P({ hF: [10, -96], head: [7, -116], hB: [-4, -54] }), pulse(t, 6, 2.2, 2.4));
      } else {
        const fade = 1 - seg(T, this.dur - 0.5, this.dur);
        const ws = T < 4 ? walkSeg(T, 0, 0.8, HOME, AT) : walkSeg(T, 4.6, 5.6, AT, HOME);
        x = ws.x;
        gait = ws.dir < 0 ? { ph: -ws.ph, amp: ws.amp, stride: ws.stride } : { ph: ws.ph, amp: ws.amp, stride: ws.stride };

        const grab = E.soft(seg(T, 0.9, 1.35)) * (1 - E.soft(seg(T, 2.2, 2.6)));
        leverK = E.out3(seg(T, 1.45, 1.85)) * (1 - E.soft(seg(T, 5.4, 5.95)));
        onK = E.soft(seg(T, 1.95, 2.35)) * (1 - E.soft(seg(T, 5.5, 6.0)));
        scoreK = E.sm(seg(T, 2.5, 3.4)) * fade;
        cheer = E.back(seg(T, 2.9, 3.3)) * (1 - E.soft(seg(T, 3.9, 4.3)));
        sparkK = seg(T, 1.85, 2.25);
        plusK = seg(T, 2.5, 3.5);

        const kn = knobPos(leverK);
        pose = mix(pose, P({ hF: lp(kn, x, 0, 1), hB: [-4, -54], head: [6, -114], chest: [2, -89] }), grab);
        pose = mix(pose, P({ hF: [14, -132], hB: [-10, -130], head: [3, -118] }), cheer);
      }
      pose = legs(pose, gait.ph, gait.amp, { arms: false, stride: gait.stride });

      cabinet(g, onK, scoreK, t);
      lever(g, leverK);
      const J = fig(g, pose, x, 0);
      if (T >= 0) {
        sparks(g, knobPos(1)[0], knobPos(1)[1] + 8, sparkK, 15, 5, C.amber);
        floatText(g, '+1', SCR.x + SCR.w / 2, SCR.y - 4, plusK, C.greenInk);
      }
      return J;
    },
  };
})();
