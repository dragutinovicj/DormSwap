import * as THREE from 'three'
import type { Dorm } from './dorms'

type BoxPart = [number, number, number, number, number, number]

const materials = {
  concrete: ['#c6ccd0', '#ede8d7', '#a3baca'],
  blue: ['#839fb5', '#e1e1d5', '#406484'],
  red: ['#d6cabd', '#f2e6d2', '#8d413c'],
  brick: ['#a88074', '#c5a690', '#79544b'],
  ochre: ['#cbb583', '#ebddbb', '#98825f'],
  classic: ['#d8d1bd', '#f0e8d4', '#aca189'],
  stone: ['#bdb9b1', '#ded7c7', '#928c85'],
  yellow: ['#adb1a9', '#e8bd58', '#4c6e91'],
}

const tones = {
  base: '#354762', trim: '#7183a3', paving: '#8c9a9d', road: '#475874',
  line: '#d0d4c3', grass: '#638a79', trunk: '#705b50', shade: '#213650',
  steel: '#5d7489', bright: '#afc1c0', blue: '#6893ad', warm: '#eab475', grey: '#455e76',
}

export function makeDorm(dorm: Dorm) {
  const group = new THREE.Group()
  const boxes = new Map<string, BoxPart[]>()
  const box = (color: string, part: BoxPart) => {
    const parts = boxes.get(color) ?? []
    parts.push(part)
    boxes.set(color, parts)
  }

  box(tones.base, [11.9, 0.35, 7.3, 0, -0.20, 0])
  box(tones.trim, [11.97, 0.10, 7.37, 0, -0.39, 0])
  box(tones.paving, [11.72, 0.07, 7.13, 0, 0, 0])
  box(tones.road, [11.68, 0.038, 1.24, 0, 0.053, 2.87])
  box(tones.grass, [1.49, 0.056, 5.48, -5.01, 0.06, -0.57])
  box(tones.grass, [1.08, 0.056, 5.40, 5.20, 0.06, -0.61])
  if (dorm.campus) {
    box(tones.grass, [0.82, 0.055, 4.49, -1.55, 0.062, -0.53])
    box(tones.grass, [0.82, 0.055, 4.49, 1.55, 0.062, -0.53])
  }
  for (let i = -5; i <= 5; i++) box(tones.line, [0.45, 0.012, 0.028, i, 0.077, 3.04])
  for (let i = 0; i < 6; i++) box(tones.line, [0.065, 0.012, 0.45, -3.6 + i * 0.13, 0.08, 2.92])

  if (dorm.podium) {
    const [width, depth, x, z] = dorm.podium
    box('#a5b8c8', [width, 1.01, depth, x, 0.55, z])
    box('#e1e0d4', [width + 0.2, 0.13, depth + 0.2, x, 1.05, z])
    box(tones.shade, [width - 0.35, 0.54, 0.03, x, 0.51, z + depth / 2 + 0.021])
    for (let i = 0; i < 14; i++) {
      const xx = x - width * 0.44 + (i * width * 0.88) / 13
      box(i % 5 ? tones.blue : tones.bright, [0.39, 0.44, 0.043, xx, 0.52, z + depth / 2 + 0.044])
    }
    box('#eee7d5', [2.56, 0.13, 0.72, x, 0.85, z + depth / 2 + 0.43])
    box('#253e57', [1.36, 0.59, 0.03, x, 0.47, z + depth / 2 + 0.061])
  }

  dorm.blocks.forEach((block, index) => {
    const [wall, band, accent] = materials[block.facade]
    const { x, z, width, depth, floors } = block
    const story = block.floorHeight ?? 0.61
    const base = block.base ?? 0.08
    const height = floors * story
    const isClassic = block.facade === 'classic' || block.facade === 'stone'
    const columns = Math.max(2, Math.round(width / (isClassic ? 0.9 : 0.51)))

    box(wall, [width, height, depth, x, base + height / 2, z])
    box(accent, [width + 0.065, 0.12, depth + 0.065, x, base + 0.065, z])
    box(band, [width + 0.14, 0.105, depth + 0.14, x, base + height + 0.027, z])
    const roofTop = base + height + 0.08

    if (block.roof === 'pitched' || block.roof === 'red' || block.roof === 'blue') {
      const halfDepth = depth / 2 + 0.13
      const cross = new THREE.Shape()
      cross.moveTo(-halfDepth, 0)
      cross.lineTo(halfDepth, 0)
      cross.lineTo(halfDepth * 0.51, 0.52)
      cross.lineTo(-halfDepth * 0.51, 0.52)
      cross.closePath()
      const roofColor = block.roof === 'blue' ? '#4b7795' : block.roof === 'red' ? '#914446' : '#87554d'
      const roof = new THREE.Mesh(new THREE.ExtrudeGeometry(cross, { depth: width + 0.21, bevelEnabled: false }),
        new THREE.MeshStandardMaterial({ color: roofColor, roughness: 0.84 }))
      roof.position.set(x - (width + 0.21) / 2, roofTop, z)
      roof.rotation.y = Math.PI / 2
      roof.castShadow = true
      roof.receiveShadow = true
      group.add(roof)
      for (let i = 0; i < Math.max(2, Math.floor(columns / 2)); i++) {
        const xx = x - width * 0.38 + i * (width * 0.76 / (Math.max(2, Math.floor(columns / 2)) - 1))
        box('#c5c2b4', [0.18, 0.25, 0.17, xx, roofTop + 0.16, z + depth * 0.37])
        box(tones.shade, [0.104, 0.13, 0.026, xx, roofTop + 0.17, z + depth * 0.37 + 0.09])
      }
    } else if (block.roof === 'terrace') {
      for (const side of [-1, 1]) {
        box(band, [width + 0.10, 0.13, 0.10, x, roofTop + 0.055, z + side * depth / 2])
        box(band, [0.10, 0.13, depth, x + side * width / 2, roofTop + 0.055, z])
      }
    } else {
      box(accent, [0.64, 0.22, 0.66, x + width * 0.23, roofTop + 0.10, z - depth * 0.15])
      box(band, [0.68, 0.05, 0.70, x + width * 0.23, roofTop + 0.23, z - depth * 0.15])
    }

    if (block.core) {
      for (const side of [-1, 1]) {
        const face = z + side * (depth / 2 + 0.022)
        box(accent, [width * 0.81, height, 0.063, x, base + height / 2, face])
        for (let floor = 0; floor < floors; floor++) {
          box(floor % 3 === 0 ? tones.bright : tones.blue,
            [width * 0.59, story * 0.59, 0.025, x, base + (floor + 0.55) * story, face + side * 0.045])
        }
      }
      return
    }

    for (let floor = 0; floor < floors; floor++) {
      const y = base + floor * story
      for (const side of [-1, 1]) {
        const face = z + side * (depth / 2 + 0.018)
        const openingWidth = (width - 0.32) / columns
        for (let col = 0; col < columns; col++) {
          const xx = x - width / 2 + 0.16 + openingWidth * (col + 0.5)
          const seed = (floor * 17 + col * 11 + index * 9 + side + 40) % 23
          const glass = seed === 10 || seed === 16 ? tones.warm : seed < 9 ? tones.blue : seed < 15 ? tones.grey : tones.bright
          const glassWidth = openingWidth * (isClassic ? 0.64 : 0.85)
          const glassHeight = story * (isClassic ? 0.55 : 0.43)
          box(tones.shade, [glassWidth + 0.039, glassHeight + 0.044, 0.031, xx, y + story * 0.58, face])
          box(glass, [glassWidth, glassHeight, 0.025, xx, y + story * 0.58, face + side * 0.023])
          box(band, [0.020, glassHeight, 0.038, xx, y + story * 0.58, face + side * 0.029])
          if (isClassic) {
            box(band, [glassWidth + 0.13, 0.055, 0.07, xx, y + story * 0.88, face])
            box(band, [glassWidth + 0.13, 0.045, 0.071, xx, y + story * 0.27, face])
          }
        }
        box(floor === 0 && block.facade === 'red' ? accent : band,
          [width + 0.019, story * 0.19, 0.099, x, y + story * 0.19, face + side * 0.023])
        if (block.balconies && floor > 0) {
          box(band, [width * 0.90, story * 0.12, 0.28, x, y + story * 0.29, face + side * 0.12])
          box(accent, [width * 0.90, 0.028, 0.03, x, y + story * 0.60, face + side * 0.24])
          for (let post = 0; post <= columns; post++) {
            box(accent, [0.026, story * 0.30, 0.028, x - width * 0.445 + post * (width * 0.89 / columns),
              y + story * 0.45, face + side * 0.24])
          }
        }
      }

      for (const side of [-1, 1]) {
        const face = x + side * (width / 2 + 0.024)
        const sideColumns = Math.max(2, Math.round(depth / 0.8))
        for (let col = 0; col < sideColumns; col++) {
          const zz = z - depth * 0.34 + (depth * 0.68 / (sideColumns - 1)) * col
          box(tones.shade, [0.035, story * 0.46, 0.30, face, y + story * 0.58, zz])
          box((floor + index + col) % 7 === 5 ? tones.warm : tones.blue,
            [0.023, story * 0.37, 0.25, face + side * 0.024, y + story * 0.58, zz])
        }
        box(band, [0.080, story * 0.18, depth + 0.039, face + side * 0.01, y + story * 0.19, z])
      }
    }
  })

  const trees = [[-4.95, -2.55, 0.97], [-4.95, 1.12, 0.91], [4.99, -2.34, 1.07],
    [5.08, 1.37, 0.89], [-3.83, -3.02, 0.79]]
  if (dorm.campus) trees.push([0.01, 1.67, 0.68], [-1.45, -1.42, 0.62], [1.47, -1.54, 0.66])
  const foliage = new THREE.DodecahedronGeometry(0.48)
  const treeMaterials = ['#83a995', '#527968', '#92ac89'].map((color) =>
    new THREE.MeshStandardMaterial({ color, roughness: 0.92 }))
  trees.forEach(([x, z, scale], i) => {
    box(tones.trunk, [0.083, 0.57 * scale, 0.083, x, 0.38 * scale, z])
    const crown = new THREE.Mesh(foliage, treeMaterials[i % treeMaterials.length])
    crown.position.set(x, 0.84 * scale, z)
    crown.scale.set(0.86 * scale, 1.2 * scale, 0.88 * scale)
    crown.rotation.set(i * 0.15, i * 1.15, 0.12)
    crown.castShadow = true
    crown.receiveShadow = true
    group.add(crown)
  })

  const cube = new THREE.BoxGeometry(1, 1, 1)
  const transform = new THREE.Matrix4()
  for (const [color, parts] of boxes) {
    const mesh = new THREE.InstancedMesh(cube, new THREE.MeshStandardMaterial({ color, roughness: 0.78 }), parts.length)
    parts.forEach(([width, height, depth, x, y, z], index) => {
      transform.makeScale(width, height, depth).setPosition(x, y, z)
      mesh.setMatrixAt(index, transform)
    })
    mesh.castShadow = true
    mesh.receiveShadow = true
    group.add(mesh)
  }
  return group
}
