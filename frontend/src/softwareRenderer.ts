import { BufferGeometry, Color, Group, InstancedMesh, Matrix4, Mesh,
  MeshStandardMaterial, OrthographicCamera, Vector3 } from 'three'

type Face = {
  vertices: [Vector3, Vector3, Vector3]
  normal: Vector3
  color: Color
}

function prepareFaces(dorm: Group): Face[] {
  const faces: Face[] = []
  const instance = new Matrix4()
  const transform = new Matrix4()
  const edgeA = new Vector3()
  const edgeB = new Vector3()

  dorm.traverse((part) => {
    if (!(part instanceof Mesh) || !(part.geometry instanceof BufferGeometry)
      || !(part.material instanceof MeshStandardMaterial)) return
    part.updateMatrix()
    const position = part.geometry.getAttribute('position')
    const indices = part.geometry.index
    const count = indices ? indices.count : position.count
    const copies = part instanceof InstancedMesh ? part.count : 1

    for (let copy = 0; copy < copies; copy++) {
      transform.copy(part.matrix)
      if (part instanceof InstancedMesh) {
        part.getMatrixAt(copy, instance)
        transform.multiply(instance)
      }
      for (let i = 0; i < count; i += 3) {
        const vertices = [i, i + 1, i + 2].map((index) =>
          new Vector3().fromBufferAttribute(position, indices ? indices.getX(index) : index)
            .applyMatrix4(transform)
        ) as Face['vertices']
        const [a, b, c] = vertices
        const normal = new Vector3().crossVectors(edgeA.subVectors(b, a), edgeB.subVectors(c, a)).normalize()
        faces.push({ vertices, normal, color: part.material.color })
      }
    }
  })
  return faces
}

export function makeSoftwareRenderer(host: HTMLDivElement, dorm: Group) {
  const canvas = document.createElement('canvas')
  const drawingContext = canvas.getContext('2d')
  if (!drawingContext) return null
  const context = drawingContext
  canvas.setAttribute('aria-hidden', 'true')
  const faces = prepareFaces(dorm)
  let image = context.createImageData(1, 1)
  let depth = new Float32Array(1)
  const transform = new Matrix4()
  const rotation = new Matrix4()
  const direction = new Vector3()
  const light = new Vector3(-0.45, 0.85, 0.50).normalize()
  const a = new Vector3()
  const b = new Vector3()
  const c = new Vector3()
  const normal = new Vector3()
  const axis = new Vector3(0, 1, 0)
  const rgb = new Color()

  function setSize(width: number, height: number) {
    const scale = Math.min(window.devicePixelRatio || 1, 1.2, 900 / width)
    canvas.width = Math.max(1, Math.round(width * scale))
    canvas.height = Math.max(1, Math.round(height * scale))
    image = context.createImageData(canvas.width, canvas.height)
    depth = new Float32Array(canvas.width * canvas.height)
  }

  function render(camera: OrthographicCamera, angle: number) {
    const width = canvas.width
    const height = canvas.height
    depth.fill(Infinity)
    image.data.fill(0)
    camera.updateMatrixWorld()
    camera.getWorldDirection(direction).negate()
    transform.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse)
      .multiply(rotation.makeRotationY(angle))

    for (const face of faces) {
      normal.copy(face.normal).applyAxisAngle(axis, angle)
      if (normal.dot(direction) <= 0.001) continue
      a.copy(face.vertices[0]).applyMatrix4(transform)
      b.copy(face.vertices[1]).applyMatrix4(transform)
      c.copy(face.vertices[2]).applyMatrix4(transform)
      a.set((a.x + 1) * width / 2, (1 - a.y) * height / 2, a.z)
      b.set((b.x + 1) * width / 2, (1 - b.y) * height / 2, b.z)
      c.set((c.x + 1) * width / 2, (1 - c.y) * height / 2, c.z)
      const minX = Math.max(0, Math.floor(Math.min(a.x, b.x, c.x)))
      const maxX = Math.min(width - 1, Math.ceil(Math.max(a.x, b.x, c.x)))
      const minY = Math.max(0, Math.floor(Math.min(a.y, b.y, c.y)))
      const maxY = Math.min(height - 1, Math.ceil(Math.max(a.y, b.y, c.y)))
      const denominator = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y)
      if (Math.abs(denominator) < 0.01) continue
      const shade = 0.53 + Math.max(0, normal.dot(light)) * 0.50 + Math.max(0, normal.y) * 0.07
      rgb.copy(face.color).multiplyScalar(shade).convertLinearToSRGB()
      const red = Math.min(255, rgb.r * 255)
      const green = Math.min(255, rgb.g * 255)
      const blue = Math.min(255, rgb.b * 255)
      for (let y = minY; y <= maxY; y++) {
        const deltaY = y + 0.5 - c.y
        for (let x = minX; x <= maxX; x++) {
          const deltaX = x + 0.5 - c.x
          const first = ((b.y - c.y) * deltaX + (c.x - b.x) * deltaY) / denominator
          const second = ((c.y - a.y) * deltaX + (a.x - c.x) * deltaY) / denominator
          const third = 1 - first - second
          if (first < -0.001 || second < -0.001 || third < -0.001) continue
          const z = first * a.z + second * b.z + third * c.z
          const pixel = x + y * width
          if (z >= depth[pixel]) continue
          depth[pixel] = z
          const offset = pixel * 4
          image.data[offset] = red
          image.data[offset + 1] = green
          image.data[offset + 2] = blue
          image.data[offset + 3] = 255
        }
      }
    }
    context.putImageData(image, 0, 0)
  }

  host.appendChild(canvas)
  return { canvas, render, setSize }
}
