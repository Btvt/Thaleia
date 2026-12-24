import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

// Local-only 3D viewer for the Thaleia Baby page.
// Every asset (Three.js, GLB models) is bundled in the APK under assets/baby/.
// The Android side blocks every request outside this local origin.

const params = new URLSearchParams(window.location.search);
const query = (key, fallback) => params.get(key) || fallback;
const MODEL_PATTERN = /^stage_[a-z_]+$/;

function validModel(value) {
  return MODEL_PATTERN.test(value || '') ? value : 'stage_early';
}

let currentModelId = validModel(params.get('model'));
let animations = (params.get('anims') || '').split(',').filter(Boolean);

const stageEl = document.getElementById('stage');
const loadingEl = document.getElementById('loading');
const fallbackEl = document.getElementById('fallback');

const text = {
  loading: query('loading', 'Loading…'),
  webgl: query('webgl', '3D view is not available on this device.'),
  failed: query('failed', 'Could not show the 3D model.'),
};

// Theme colours from the app: a soft belly-like backdrop behind the transparent canvas.
function parseHex(value, fallback) {
  const match = /^#([0-9a-f]{6})$/i.exec(value || '');
  if (!match) return parseHex(fallback, '#2f3732');
  const n = parseInt(match[1], 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function mixHex(a, b, t) {
  const ca = parseHex(a, '#2f3732');
  const cb = parseHex(b, '#2f3732');
  const c = ca.map((v, i) => Math.round(v + (cb[i] - v) * t));
  return `#${c.map((v) => v.toString(16).padStart(2, '0')).join('')}`;
}

const bgColor = query('bg', '#2f3732');
const glowColor = query('glow', '#47584b');
const rootStyle = document.documentElement.style;
rootStyle.setProperty('--fg', query('fg', '#444444'));
rootStyle.setProperty('--bg', bgColor);
rootStyle.setProperty('--glow', glowColor);
// Belly interior tints derived from the theme colours: warm wall, deep rim, soft light.
rootStyle.setProperty('--womb-wall', mixHex(bgColor, '#b9796f', 0.34));
rootStyle.setProperty('--womb-deep', mixHex(bgColor, '#1a1212', 0.38));
rootStyle.setProperty('--womb-light', mixHex(glowColor, '#f7dccb', 0.26));
document.documentElement.lang = query('lang', 'en');

loadingEl.textContent = text.loading;

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

function showFallback(message) {
  loadingEl.hidden = true;
  fallbackEl.textContent = message;
  fallbackEl.hidden = false;
}

function webglAvailable() {
  try {
    const canvas = document.createElement('canvas');
    return !!(window.WebGLRenderingContext && (canvas.getContext('webgl2') || canvas.getContext('webgl')));
  } catch (error) {
    return false;
  }
}

let renderer = null;
let scene = null;
let camera = null;
let controls = null;
let activeHolder = null;
let activeBaseScale = 1;
let activeFading = false;
let fades = [];
let motes = null;
let moteTexture = null; // soft backdrop dots, disposed with the viewer
let rafId = 0;
let disposed = false;
let loadToken = 0;
let pixelRatioCap = 1;
let frames = 0;
let frameTime = 0;
let lastTime = 0;
const clock = new THREE.Clock();

const DEFAULT_CAMERA = new THREE.Vector3(0, 0.04, 2.65);
const FADE_OUT_MS = 220;
const FADE_IN_MS = 340;

function disposeObject(object) {
  object.traverse((node) => {
    if (node.geometry) node.geometry.dispose();
    if (node.material) {
      const materials = Array.isArray(node.material) ? node.material : [node.material];
      materials.forEach((material) => {
        for (const key of Object.keys(material)) {
          const value = material[key];
          if (value && value.isTexture) value.dispose();
        }
        material.dispose();
      });
    }
  });
}

function setOpacity(holder, opacity) {
  holder.traverse((node) => {
    if (!node.material) return;
    const materials = Array.isArray(node.material) ? node.material : [node.material];
    materials.forEach((material) => {
      material.transparent = opacity < 1;
      material.opacity = opacity;
      material.depthWrite = opacity >= 1;
    });
  });
}

function removeHolder(holder) {
  if (!holder) return;
  if (scene) scene.remove(holder);
  disposeObject(holder);
}

function finishFades() {
  fades.forEach((fade) => {
    if (fade.removeOnEnd) {
      removeHolder(fade.holder);
    } else if (fade.holder) {
      setOpacity(fade.holder, 1);
      fade.holder.scale.setScalar(fade.baseScale);
    }
  });
  fades = [];
  activeFading = false;
}

function resetView() {
  if (!camera || !controls) return;
  camera.position.copy(DEFAULT_CAMERA);
  controls.target.set(0, 0, 0);
  camera.lookAt(0, 0, 0);
  if (activeHolder) {
    finishFades();
    activeHolder.rotation.set(0, 0, 0);
    activeHolder.position.set(0, 0, 0);
    activeHolder.scale.setScalar(activeBaseScale);
    setOpacity(activeHolder, 1);
  }
  controls.update();
}

function prepareHolder(gltfScene) {
  const box = new THREE.Box3().setFromObject(gltfScene);
  const center = box.getCenter(new THREE.Vector3());
  const size = box.getSize(new THREE.Vector3());
  gltfScene.position.sub(center);
  const holder = new THREE.Group();
  holder.add(gltfScene);
  const baseScale = 1 / Math.max(size.x, size.y, size.z, 0.001);
  holder.scale.setScalar(baseScale);
  return { holder, baseScale };
}

function startFade(holder, baseScale, fromOpacity, toOpacity, fromScale, toScale, duration, removeOnEnd) {
  if (reducedMotion) duration = 0;
  const fade = {
    holder,
    baseScale,
    fromOpacity,
    toOpacity,
    fromScale,
    toScale,
    duration,
    start: performance.now(),
    removeOnEnd,
  };
  fades.push(fade);
  if (duration === 0) {
    const done = updateFade(fade, fade.start);
    if (done) endFade(fade);
  }
  return fade;
}

function updateFade(fade, now) {
  const t = fade.duration <= 0 ? 1 : Math.min(1, (now - fade.start) / fade.duration);
  const eased = 1 - Math.pow(1 - t, 3);
  const opacity = fade.fromOpacity + (fade.toOpacity - fade.fromOpacity) * eased;
  const scaleMul = fade.fromScale + (fade.toScale - fade.fromScale) * eased;
  setOpacity(fade.holder, opacity);
  fade.holder.scale.setScalar(fade.baseScale * scaleMul);
  return t >= 1;
}

function endFade(fade) {
  if (fade.removeOnEnd) {
    removeHolder(fade.holder);
  } else {
    setOpacity(fade.holder, 1);
    fade.holder.scale.setScalar(fade.baseScale);
    if (fade.holder === activeHolder) activeFading = false;
  }
}

async function swapModel(modelId, isInitial) {
  const token = ++loadToken;
  if (isInitial) {
    loadingEl.hidden = false;
    loadingEl.textContent = text.loading;
  }
  fallbackEl.hidden = true;
  try {
    const loader = new GLTFLoader();
    const gltf = await loader.loadAsync(`./models/${modelId}.glb`);
    if (disposed || token !== loadToken) {
      disposeObject(gltf.scene);
      return;
    }
    const prepared = prepareHolder(gltf.scene);
    const previous = activeHolder;
    if (previous) {
      // Elegant hand-over: fade and shrink the old model out, fade and grow the new one in.
      // Any transition still in flight is completed first, so only two models are visible.
      const leftovers = fades;
      fades = [];
      leftovers.forEach((fade) => {
        if (fade.removeOnEnd) {
          removeHolder(fade.holder);
        } else {
          setOpacity(fade.holder, 1);
          fade.holder.scale.setScalar(fade.baseScale);
        }
      });
      activeFading = false;
      startFade(previous, activeBaseScale, 1, 0, 1, 0.92, FADE_OUT_MS, true);
      setOpacity(prepared.holder, 0);
      prepared.holder.scale.setScalar(prepared.baseScale * 0.94);
      scene.add(prepared.holder);
      activeHolder = prepared.holder;
      activeBaseScale = prepared.baseScale;
      activeFading = true;
      startFade(prepared.holder, prepared.baseScale, 0, 1, 0.94, 1, FADE_IN_MS, false);
    } else {
      prepared.holder.scale.setScalar(prepared.baseScale);
      setOpacity(prepared.holder, 1);
      scene.add(prepared.holder);
      activeHolder = prepared.holder;
      activeBaseScale = prepared.baseScale;
      activeFading = false;
      resetView();
    }
    loadingEl.hidden = true;
    console.info(isInitial ? 'babyViewer ready' : 'babyViewer stage', modelId);
  } catch (error) {
    if (disposed || token !== loadToken) return;
    console.error('babyViewer load failed', error && error.message ? error.message : error);
    showFallback(text.failed);
  }
}

function applyAnimations(elapsed) {
  if (!activeHolder || activeFading) return;
  if (reducedMotion) {
    activeHolder.position.set(0, 0, 0);
    activeHolder.rotation.set(0, 0, 0);
    activeHolder.scale.setScalar(activeBaseScale);
    return;
  }
  let bob = 0;
  let breath = 0;
  let beat = 0;
  let sway = 0;
  if (animations.includes('float_subtle')) bob = Math.sin(elapsed * 0.9) * 0.012;
  if (animations.includes('breathing_subtle')) breath = Math.sin(elapsed * 2 * Math.PI * 0.35) * 0.008;
  if (animations.includes('heartbeat_subtle')) {
    beat = Math.max(0, Math.sin(elapsed * 2 * Math.PI * 2.1)) * 0.003;
  }
  if (animations.includes('kick_subtle')) sway = Math.sin(elapsed * 2 * Math.PI * 0.45) * 0.035;
  activeHolder.position.set(0, bob, 0);
  activeHolder.rotation.set(0, 0, sway);
  activeHolder.scale.setScalar(activeBaseScale * (1 + breath + beat));
}

function renderFrame(now) {
  if (disposed) return;
  rafId = requestAnimationFrame(renderFrame);
  const dt = lastTime === 0 ? 0 : Math.min((now - lastTime) / 1000, 0.1);
  lastTime = now;

  if (fades.length > 0) {
    const remaining = [];
    fades.forEach((fade) => {
      if (updateFade(fade, now)) {
        endFade(fade);
      } else {
        remaining.push(fade);
      }
    });
    fades = remaining;
  }

  controls.update();
  const elapsed = clock.getElapsedTime();
  applyAnimations(elapsed);
  applyMotes(elapsed);
  renderer.render(scene, camera);

  // Adaptive quality: lower the pixel ratio if frames become slow.
  frames += 1;
  frameTime += dt;
  if (frames >= 45) {
    const average = frameTime / frames;
    frames = 0;
    frameTime = 0;
    if (average > 0.03 && pixelRatioCap > 1.0) {
      pixelRatioCap = Math.max(1.0, pixelRatioCap - 0.5);
      renderer.setPixelRatio(pixelRatioCap);
      renderer.setSize(stageEl.clientWidth || 1, stageEl.clientHeight || 1, false);
    }
  }
}

// Soft, slow floating light dots behind the model for a calm immersive feel.
// They are plain sprites (no new assets) and stay still with reduced motion.
function createBackdropMotes() {
  const canvas = document.createElement('canvas');
  canvas.width = 64;
  canvas.height = 64;
  const ctx = canvas.getContext('2d');
  if (!ctx) return null;
  const gradient = ctx.createRadialGradient(32, 32, 0, 32, 32, 32);
  gradient.addColorStop(0, 'rgba(255,255,255,0.95)');
  gradient.addColorStop(0.45, 'rgba(255,255,255,0.35)');
  gradient.addColorStop(1, 'rgba(255,255,255,0)');
  ctx.fillStyle = gradient;
  ctx.fillRect(0, 0, 64, 64);
  moteTexture = new THREE.CanvasTexture(canvas);
  const group = new THREE.Group();
  const count = 16;
  for (let i = 0; i < count; i += 1) {
    const material = new THREE.SpriteMaterial({
      map: moteTexture,
      transparent: true,
      depthWrite: false,
      opacity: 0.16,
    });
    const sprite = new THREE.Sprite(material);
    // Deterministic spread (no random): evenly spaced with varied depth and size.
    const t = i / count;
    const x = Math.sin(t * Math.PI * 2 * 3.1) * 1.5 + (i % 3 - 1) * 0.22;
    const y = Math.cos(t * Math.PI * 2 * 2.3) * 0.95 + (i % 2 === 0 ? 0.12 : -0.12);
    const z = -1.7 + (i % 4) * 0.28;
    const scale = 0.09 + (i % 5) * 0.035;
    sprite.position.set(x, y, z);
    sprite.scale.setScalar(scale);
    sprite.userData.baseY = y;
    sprite.userData.phase = i * 0.7;
    sprite.userData.speed = 0.22 + (i % 3) * 0.07;
    material.opacity = 0.10 + (i % 3) * 0.04;
    group.add(sprite);
  }
  return group;
}

function applyMotes(elapsed) {
  if (!motes) return;
  if (reducedMotion) {
    motes.children.forEach((sprite) => { sprite.position.y = sprite.userData.baseY; });
    return;
  }
  motes.children.forEach((sprite) => {
    const { baseY, phase, speed } = sprite.userData;
    sprite.position.y = baseY + Math.sin(elapsed * speed + phase) * 0.06;
    sprite.material.opacity = 0.10 + 0.06 * (0.5 + 0.5 * Math.sin(elapsed * speed * 0.8 + phase));
  });
}

function startViewer() {
  try {
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: 'default' });
  } catch (error) {
    showFallback(text.webgl);
    return;
  }
  renderer.setClearColor(0x000000, 0);
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  pixelRatioCap = Math.min(window.devicePixelRatio || 1, renderer.capabilities.isWebGL2 ? 2 : 1.5);
  renderer.setPixelRatio(pixelRatioCap);
  renderer.setSize(stageEl.clientWidth || 1, stageEl.clientHeight || 1, false);
  stageEl.appendChild(renderer.domElement);

  scene = new THREE.Scene();
  camera = new THREE.PerspectiveCamera(34, (stageEl.clientWidth || 1) / (stageEl.clientHeight || 1), 0.05, 20);
  camera.position.copy(DEFAULT_CAMERA);

  const hemisphere = new THREE.HemisphereLight(0xffffff, 0x8a6b6b, 2.4);
  scene.add(hemisphere);
  const key = new THREE.DirectionalLight(0xffffff, 2.2);
  key.position.set(1.4, 2.0, 2.4);
  scene.add(key);
  const fill = new THREE.DirectionalLight(0xffe4d6, 0.9);
  fill.position.set(-1.6, -0.4, -1.4);
  scene.add(fill);

  controls = new OrbitControls(camera, renderer.domElement);
  controls.enableDamping = true;
  controls.dampingFactor = 0.08;
  controls.enablePan = false;
  controls.rotateSpeed = 0.85;
  controls.zoomSpeed = 0.8;
  controls.minDistance = 1.3;
  controls.maxDistance = 4.6;
  controls.minPolarAngle = 0.25;
  controls.maxPolarAngle = Math.PI - 0.25;
  controls.target.set(0, 0, 0);
  controls.update();
  controls.saveState();

  motes = createBackdropMotes();
  if (motes) scene.add(motes);

  const resize = () => {
    if (!renderer || !camera) return;
    const width = stageEl.clientWidth || 1;
    const height = stageEl.clientHeight || 1;
    camera.aspect = width / height;
    camera.updateProjectionMatrix();
    renderer.setSize(width, height, false);
  };
  window.addEventListener('resize', resize);
  if (window.ResizeObserver) {
    new ResizeObserver(resize).observe(stageEl);
  }

  swapModel(currentModelId, true);
  rafId = requestAnimationFrame(renderFrame);
}

if (!webglAvailable()) {
  showFallback(text.webgl);
} else {
  startViewer();
}

function stopLoop() {
  if (rafId) cancelAnimationFrame(rafId);
  rafId = 0;
}

function startLoop() {
  if (disposed || rafId || !renderer) return;
  lastTime = 0;
  frames = 0;
  frameTime = 0;
  rafId = requestAnimationFrame(renderFrame);
}

document.addEventListener('visibilitychange', () => {
  if (document.hidden) stopLoop();
  else startLoop();
});

function disposeViewer() {
  if (disposed) return;
  disposed = true;
  stopLoop();
  loadToken += 1;
  if (renderer) {
    fades.forEach((fade) => removeHolder(fade.holder));
    fades = [];
    removeHolder(activeHolder);
    activeHolder = null;
    if (motes) {
      motes.children.forEach((sprite) => sprite.material.dispose());
      motes.clear();
      motes = null;
    }
    if (moteTexture) {
      moteTexture.dispose();
      moteTexture = null;
    }
    if (scene) scene.clear();
    controls && controls.dispose();
    renderer.dispose();
    renderer.forceContextLoss();
    const canvas = renderer.domElement;
    if (canvas && canvas.parentNode) canvas.parentNode.removeChild(canvas);
    renderer = null;
    scene = null;
    camera = null;
    controls = null;
  }
}

window.babyViewer = {
  setStage(modelId, newAnimations) {
    const next = validModel(modelId);
    animations = String(newAnimations || '').split(',').filter(Boolean);
    if (next === currentModelId && activeHolder) return;
    currentModelId = next;
    swapModel(next, false);
  },
  reset: resetView,
  dispose: disposeViewer,
};

window.addEventListener('beforeunload', disposeViewer);
