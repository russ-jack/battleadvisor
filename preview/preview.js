(() => {
  'use strict';

  const MotionLib = window.Motion;
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const stage = $('#stage');
  const panel = $('#advisor');
  const recommendation = $('#recommendation');
  const underline = $('.rec-underline');
  const moveOptions = $$('.move-option');
  const rows = $$('.hud-row');
  const typePills = $$('.type-pill');

  // The whole mock is authored in Minecraft GUI units (640x360) and scaled to
  // the viewport, exactly like Minecraft's GUI scale setting.
  function fitStage() {
    const scale = Math.min(window.innerWidth / 640, window.innerHeight / 360);
    stage.style.setProperty('--scale', String(scale));
  }
  fitStage();
  window.addEventListener('resize', fitStage);

  function animate(targets, keyframes, options) {
    if (!MotionLib || reducedMotion || !targets || targets.length === 0) {
      return { finished: Promise.resolve() };
    }
    return MotionLib.animate(targets, keyframes, options);
  }

  async function boot() {
    await document.fonts.ready;

    const entrance = [];

    entrance.push(animate(panel, {
      opacity: [0, 1],
      y: [-12, 0],
      scale: [0.965, 1]
    }, {
      type: 'spring',
      stiffness: 240,
      damping: 24,
      mass: 0.7,
      delay: 0.18
    }).finished);

    entrance.push(animate($('.party-rail'), {
      opacity: [0, 1],
      x: [-16, 0]
    }, { duration: 0.5, easing: 'ease-out', delay: 0.05 }).finished);

    entrance.push(animate($('.enemy-card'), {
      opacity: [0, 1],
      x: [16, 0]
    }, { duration: 0.5, easing: 'ease-out', delay: 0.08 }).finished);

    entrance.push(animate($('.score-card'), {
      opacity: [0, 1],
      x: [16, 0]
    }, { duration: 0.5, easing: 'ease-out', delay: 0.14 }).finished);

    entrance.push(animate($('.command-box'), {
      opacity: [0, 1],
      y: [26, 0]
    }, { duration: 0.45, easing: 'ease-out', delay: 0.1 }).finished);

    entrance.push(animate($$('.hud-row'), {
      opacity: [0, 1],
      x: [6, 0]
    }, {
      duration: 0.34,
      easing: 'ease-out',
      delay: MotionLib ? MotionLib.stagger(0.06, { startDelay: 0.55 }) : 0.55
    }).finished);

    entrance.push(animate(typePills, {
      opacity: [0, 1],
      scale: [0.8, 1]
    }, {
      duration: 0.28,
      easing: 'backOut',
      delay: MotionLib ? MotionLib.stagger(0.035, { startDelay: 0.4 }) : 0.4
    }).finished);

    entrance.push(animate($('.speed-chip'), {
      opacity: [0, 1],
      x: [-4, 0]
    }, { duration: 0.3, easing: 'ease-out', delay: 0.45 }).finished);

    entrance.push(animate(recommendation, {
      opacity: [0, 1],
      y: [5, 0]
    }, { duration: 0.35, easing: 'ease-out', delay: 0.82 }).finished);

    entrance.push(animate($('.reason'), {
      opacity: [0, 1],
      y: [5, 0]
    }, { duration: 0.35, easing: 'ease-out', delay: 0.9 }).finished);

    entrance.push(animate(underline, {
      scaleX: [0, 1]
    }, { duration: 0.5, easing: 'ease-out', delay: 0.95 }).finished);

    entrance.push(animate($('.hp-fill'), {
      scaleX: [0, 1]
    }, { duration: 0.8, easing: 'ease-out', delay: 0.25 }).finished);

    await Promise.all(entrance);

    // Ambient motion. It is intentionally subtle so it never distracts from
    // the tactical read, and it keeps running while the HUD is visible.
    animate($$('.float-slow'), { y: [0, -4, 0] }, {
      duration: 5,
      repeat: Infinity,
      easing: 'ease-in-out'
    });
    animate($$('.float-fast'), { y: [0, -6, 0] }, {
      duration: 4.2,
      repeat: Infinity,
      easing: 'ease-in-out',
      delay: 0.3
    });
    animate($('.speed-chip'), { scale: [1, 1.045, 1] }, {
      duration: 1.8,
      repeat: Infinity,
      easing: 'ease-in-out',
      delay: 0.6
    });
    animate(moveOptions[0], {
      boxShadow: [
        'inset 0 0 12px rgba(124,252,154,0.08), 0 0 8px rgba(124,252,154,0.10)',
        'inset 0 0 18px rgba(124,252,154,0.18), 0 0 16px rgba(124,252,154,0.32)',
        'inset 0 0 12px rgba(124,252,154,0.08), 0 0 8px rgba(124,252,154,0.10)'
      ]
    }, {
      duration: 2,
      repeat: Infinity,
      easing: 'ease-in-out'
    });
    animate($('.turn-badge i'), { opacity: [1, 0.35, 1] }, {
      duration: 1.6,
      repeat: Infinity,
      easing: 'ease-in-out'
    });

    window.__previewReady = true;
  }

  let hudVisible = true;
  let toggling = false;

  async function toggleHud(force) {
    if (toggling) {
      return;
    }
    const next = typeof force === 'boolean' ? force : !hudVisible;
    if (next === hudVisible) {
      return;
    }
    toggling = true;
    hudVisible = next;
    if (!MotionLib || reducedMotion) {
      panel.style.opacity = next ? '1' : '0';
    } else {
      await animate(panel, next
        ? { opacity: [0, 1], y: [-10, 0], scale: [0.985, 1] }
        : { opacity: [1, 0], y: [0, -10], scale: [1, 0.985] }, {
        duration: next ? 0.22 : 0.16,
        easing: 'ease-out'
      }).finished;
    }
    panel.style.pointerEvents = next ? '' : 'none';
    window.__hudVisible = next;
    toggling = false;
  }

  window.addEventListener('keydown', (event) => {
    const target = event.target;
    if (target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA')) {
      return;
    }
    if (event.key === 'h' || event.key === 'H') {
      toggleHud();
    }
  });

  window.__toggleHud = toggleHud;
  window.__hudVisible = true;

  boot().catch((error) => {
    console.error('HUD preview failed', error);
    window.__previewError = String(error);
  });
})();
