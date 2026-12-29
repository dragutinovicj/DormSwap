import { useEffect, useRef, useState, type PointerEvent } from 'react'
import { Box, Minus, Plus, RotateCcw, RotateCw } from 'lucide-react'
import * as THREE from 'three'
import { makeSoftwareRenderer } from './softwareRenderer'
import { makeDorm } from './dormGeometry'
import { dormImage, type Dorm } from './dorms'

const INITIAL_ROTATION = -0.14
const MIN_ZOOM = 0.82
const MAX_ZOOM = 1.45
const CAMERA_HEIGHT = 9.6

export function DormModel({ dorm: selected }: { dorm: Dorm }) {
  const container = useRef<HTMLDivElement>(null)
  const goals = useRef({ rotation: INITIAL_ROTATION, zoom: 1 })
  const activePointer = useRef<{ id: number; x: number } | null>(null)
  const [ready, setReady] = useState(false)
  const [unavailable, setUnavailable] = useState(false)

  useEffect(() => {
    const host = container.current
    if (!host) return
    const dorm = makeDorm(selected)
    let renderer: THREE.WebGLRenderer | undefined
    const gpuCanvas = document.createElement('canvas')
    const webgl = gpuCanvas.getContext('webgl2', { alpha: true, antialias: true })
    if (webgl) {
      try {
        renderer = new THREE.WebGLRenderer({ canvas: gpuCanvas, context: webgl })
        renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.65))
        renderer.setClearColor(0, 0)
        renderer.shadowMap.enabled = true
        renderer.shadowMap.type = THREE.PCFShadowMap
        renderer.toneMapping = THREE.ACESFilmicToneMapping
        renderer.toneMappingExposure = 1.21
        gpuCanvas.setAttribute('aria-hidden', 'true')
        host.appendChild(gpuCanvas)
      } catch {
        renderer = undefined
      }
    }

    const software = renderer ? null : makeSoftwareRenderer(host, dorm)
    if (!renderer && !software) {
      setUnavailable(true)
      return
    }

    const scene = new THREE.Scene()
    dorm.rotation.y = INITIAL_ROTATION
    scene.add(dorm)
    scene.add(new THREE.HemisphereLight('#d4e7ff', '#647a9a', 2.15))

    const sun = new THREE.DirectionalLight('#fff3d9', 3.65)
    sun.position.set(-5, 15, 10)
    sun.castShadow = true
    sun.shadow.mapSize.set(1024, 1024)
    Object.assign(sun.shadow.camera, { left: -11, right: 11, top: 11, bottom: -11, near: 0.5, far: 38 })
    sun.shadow.normalBias = 0.055
    scene.add(sun)

    const rim = new THREE.DirectionalLight('#779dff', 1.95)
    rim.position.set(6, 9, -8)
    scene.add(rim)

    const camera = new THREE.OrthographicCamera()
    camera.position.set(12, CAMERA_HEIGHT, 20)
    const highest = Math.max(...selected.blocks.map((block) => (block.base ?? 0.08) + block.floors * (block.floorHeight ?? 0.61)))
    camera.lookAt(0, highest > 4 ? 3.3 : 1.80, 0)
    camera.near = 0.1
    camera.far = 75

    let frame = 0
    let visible = true
    let resized = true
    let scrollStart = 0
    let scrollDistance = 1
    let scrollTarget = 0
    let scrollPosition = 0
    const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)')

    const updateScroll = () => {
      scrollTarget = reducedMotion.matches ? 0 : THREE.MathUtils.clamp(
        (window.scrollY - scrollStart) / scrollDistance, 0, 1,
      )
    }

    const measure = () => {
      const { clientWidth: width, clientHeight: height } = host
      if (!width || !height) return
      const aspect = width / height
      const view = Math.max(10.5, 14.0 / aspect)
      Object.assign(camera, {
        left: -view * aspect / 2,
        right: view * aspect / 2,
        top: view / 2,
        bottom: -view / 2,
      })
      camera.updateProjectionMatrix()
      renderer?.setSize(width, height, false)
      software?.setSize(width, height)
      const stageTop = host.getBoundingClientRect().top + window.scrollY
      scrollStart = Math.max(0, stageTop - window.innerHeight * 0.56)
      scrollDistance = Math.max(280, height * 0.84)
      updateScroll()
      resized = true
    }

    const resize = new ResizeObserver(measure)
    resize.observe(host)
    const intersection = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting })
    intersection.observe(host)
    const onLost = () => setUnavailable(true)
    gpuCanvas.addEventListener('webglcontextlost', onLost)

    window.addEventListener('scroll', updateScroll, { passive: true })
    reducedMotion.addEventListener('change', updateScroll)

    const draw = () => {
      frame = requestAnimationFrame(draw)
      if (!visible) return
      const easing = reducedMotion.matches ? 1 : 0.16
      const scrollStep = scrollTarget - scrollPosition
      scrollPosition += scrollStep * easing
      const rotationStep = goals.current.rotation + scrollPosition * 0.95 - dorm.rotation.y
      const zoomStep = goals.current.zoom - camera.zoom
      if (!resized && Math.abs(scrollStep) < 0.0007 && Math.abs(rotationStep) < 0.0007 && Math.abs(zoomStep) < 0.0007) return
      dorm.rotation.y += rotationStep * easing
      camera.position.y = CAMERA_HEIGHT - scrollPosition * 0.70
      camera.zoom += zoomStep * easing
      camera.updateProjectionMatrix()
      if (renderer) renderer.render(scene, camera)
      else software?.render(camera, dorm.rotation.y)
      if (resized) setReady(true)
      resized = false
    }
    measure()
    draw()

    return () => {
      cancelAnimationFrame(frame)
      window.removeEventListener('scroll', updateScroll)
      reducedMotion.removeEventListener('change', updateScroll)
      resize.disconnect()
      intersection.disconnect()
      gpuCanvas.removeEventListener('webglcontextlost', onLost)
      const geometry = new Set<THREE.BufferGeometry>()
      const materials = new Set<THREE.Material>()
      dorm.traverse((item) => {
        if (item instanceof THREE.Mesh) {
          geometry.add(item.geometry)
          for (const material of (Array.isArray(item.material) ? item.material : [item.material])) materials.add(material)
          if (item instanceof THREE.InstancedMesh) item.dispose()
        }
      })
      geometry.forEach((item) => item.dispose())
      materials.forEach((item) => item.dispose())
      sun.shadow.dispose()
      renderer?.dispose()
      gpuCanvas.remove()
      software?.canvas.remove()
    }
  }, [selected])

  function startDrag(event: PointerEvent<HTMLDivElement>) {
    if (unavailable || event.button !== 0) return
    activePointer.current = { id: event.pointerId, x: event.clientX }
    event.currentTarget.setPointerCapture(event.pointerId)
  }

  function moveDrag(event: PointerEvent<HTMLDivElement>) {
    const pointer = activePointer.current
    if (!pointer || pointer.id !== event.pointerId) return
    goals.current.rotation += (event.clientX - pointer.x) * 0.009
    pointer.x = event.clientX
  }

  const zoom = (difference: number) => {
    goals.current.zoom = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, goals.current.zoom + difference))
  }

  return (
      <div className="stage">
        <div className="stage-grid" />
        <span className="stage-corner stage-corner-top" aria-hidden="true" />
        <span className="stage-corner stage-corner-bottom" aria-hidden="true" />
        <div className="stage-title"><Box size={16} /> <span>{unavailable ? 'Fotografija doma' : '3D model doma'}</span></div>
        <div className="stage-photo" hidden={ready && !unavailable}>
          <img src={dormImage(selected)} alt={`Fotografija doma: ${selected.name}`} />
        </div>
        <div className="viewport" ref={container} role="img" aria-label={`Stilizovan 3D model: ${selected.name}`}
          onPointerDown={startDrag} onPointerMove={moveDrag}
          onPointerUp={() => { activePointer.current = null }}
          onPointerCancel={() => { activePointer.current = null }}
          onLostPointerCapture={() => { activePointer.current = null }} />
        {ready && !unavailable && <div className="model-controls" aria-label="Kontrole za 3D model">
          <button className="icon-button" type="button" title="Okreni ulevo" aria-label="Okreni model ulevo"
            onClick={() => { goals.current.rotation -= Math.PI / 5 }}><RotateCcw size={17} /></button>
          <button className="icon-button" type="button" title="Okreni udesno" aria-label="Okreni model udesno"
            onClick={() => { goals.current.rotation += Math.PI / 5 }}><RotateCw size={17} /></button>
          <button className="icon-button" type="button" title="Uvećaj" aria-label="Uvećaj model"
            onClick={() => zoom(0.15)}><Plus size={19} /></button>
          <button className="icon-button" type="button" title="Umanji" aria-label="Umanji model"
            onClick={() => zoom(-0.15)}><Minus size={19} /></button>
        </div>}
      </div>
  )
}
