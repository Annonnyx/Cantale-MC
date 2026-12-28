import { deflateSync, inflateSync } from "node:zlib";

/**
 * Découpe la tête 8×8 d'un skin Minecraft 64×64 / 64×32 et l'agrandit
 * au plus proche voisin. Sert les avatars Bedrock (Floodgate) quand les
 * CDN Java n'ont pas l'UUID.
 */

const PNG_SIG = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);

type DecodedPng = {
  width: number;
  height: number;
  rgba: Buffer;
};

function paeth(a: number, b: number, c: number): number {
  const p = a + b - c;
  const pa = Math.abs(p - a);
  const pb = Math.abs(p - b);
  const pc = Math.abs(p - c);
  if (pa <= pb && pa <= pc) return a;
  if (pb <= pc) return b;
  return c;
}

function decodePng(bytes: Buffer): DecodedPng | null {
  if (bytes.length < 24 || !bytes.subarray(0, 8).equals(PNG_SIG)) return null;

  let offset = 8;
  let width = 0;
  let height = 0;
  let bitDepth = 0;
  let colorType = 0;
  const idat: Buffer[] = [];

  while (offset + 8 <= bytes.length) {
    const length = bytes.readUInt32BE(offset);
    const type = bytes.subarray(offset + 4, offset + 8).toString("ascii");
    const dataStart = offset + 8;
    const dataEnd = dataStart + length;
    if (dataEnd + 4 > bytes.length) return null;
    const data = bytes.subarray(dataStart, dataEnd);
    if (type === "IHDR") {
      width = data.readUInt32BE(0);
      height = data.readUInt32BE(4);
      bitDepth = data[8];
      colorType = data[9];
    } else if (type === "IDAT") {
      idat.push(data);
    } else if (type === "IEND") {
      break;
    }
    offset = dataEnd + 4;
  }

  if (width <= 0 || height <= 0 || bitDepth !== 8) return null;
  if (colorType !== 2 && colorType !== 6) return null;

  const bpp = colorType === 6 ? 4 : 3;
  let inflated: Buffer;
  try {
    inflated = inflateSync(Buffer.concat(idat));
  } catch {
    return null;
  }

  const stride = width * bpp;
  const expected = (stride + 1) * height;
  if (inflated.length < expected) return null;

  const rgba = Buffer.alloc(width * height * 4);
  let src = 0;
  let prev = Buffer.alloc(stride);

  for (let y = 0; y < height; y += 1) {
    const filter = inflated[src];
    src += 1;
    const row = Buffer.from(inflated.subarray(src, src + stride));
    src += stride;
    for (let i = 0; i < stride; i += 1) {
      const left = i >= bpp ? row[i - bpp] : 0;
      const up = prev[i];
      const upLeft = i >= bpp ? prev[i - bpp] : 0;
      if (filter === 1) row[i] = (row[i] + left) & 255;
      else if (filter === 2) row[i] = (row[i] + up) & 255;
      else if (filter === 3) row[i] = (row[i] + Math.floor((left + up) / 2)) & 255;
      else if (filter === 4) row[i] = (row[i] + paeth(left, up, upLeft)) & 255;
      else if (filter !== 0) return null;
    }
    for (let x = 0; x < width; x += 1) {
      const di = (y * width + x) * 4;
      const si = x * bpp;
      rgba[di] = row[si];
      rgba[di + 1] = row[si + 1];
      rgba[di + 2] = row[si + 2];
      rgba[di + 3] = bpp === 4 ? row[si + 3] : 255;
    }
    prev = row;
  }

  return { width, height, rgba };
}

function crc32(buf: Buffer): number {
  let crc = 0xffffffff;
  for (let i = 0; i < buf.length; i += 1) {
    crc ^= buf[i];
    for (let j = 0; j < 8; j += 1) {
      const mask = -(crc & 1);
      crc = (crc >>> 1) ^ (0xedb88320 & mask);
    }
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function chunk(type: string, data: Buffer): Buffer {
  const typeBuf = Buffer.from(type, "ascii");
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const crcBuf = Buffer.alloc(4);
  crcBuf.writeUInt32BE(crc32(Buffer.concat([typeBuf, data])));
  return Buffer.concat([len, typeBuf, data, crcBuf]);
}

function encodePng(width: number, height: number, rgba: Buffer): Buffer {
  const stride = width * 4;
  const raw = Buffer.alloc((stride + 1) * height);
  for (let y = 0; y < height; y += 1) {
    raw[y * (stride + 1)] = 0;
    rgba.copy(raw, y * (stride + 1) + 1, y * stride, y * stride + stride);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0);
  ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  return Buffer.concat([
    PNG_SIG,
    chunk("IHDR", ihdr),
    chunk("IDAT", deflateSync(raw)),
    chunk("IEND", Buffer.alloc(0)),
  ]);
}

/** Tête + overlay, agrandie à `size` px. Null si le PNG n'est pas un skin lisible. */
export function minecraftHeadFromSkinPng(skin: ArrayBuffer, size: number): ArrayBuffer | null {
  const decoded = decodePng(Buffer.from(skin));
  if (!decoded) return null;
  if (decoded.width < 64 || decoded.height < 32) return null;

  const scale = Math.max(1, Math.round(size / 8));
  const outSize = 8 * scale;
  const out = Buffer.alloc(outSize * outSize * 4);

  for (let y = 0; y < 8; y += 1) {
    for (let x = 0; x < 8; x += 1) {
      const base = ((8 + y) * decoded.width + (8 + x)) * 4;
      const overlay = decoded.height >= 64 ? ((8 + y) * decoded.width + (40 + x)) * 4 : -1;
      let r = decoded.rgba[base];
      let g = decoded.rgba[base + 1];
      let b = decoded.rgba[base + 2];
      let a = decoded.rgba[base + 3];
      if (overlay >= 0) {
        const oa = decoded.rgba[overlay + 3] / 255;
        if (oa > 0) {
          r = Math.round(decoded.rgba[overlay] * oa + r * (1 - oa));
          g = Math.round(decoded.rgba[overlay + 1] * oa + g * (1 - oa));
          b = Math.round(decoded.rgba[overlay + 2] * oa + b * (1 - oa));
          a = Math.max(a, decoded.rgba[overlay + 3]);
        }
      }
      for (let dy = 0; dy < scale; dy += 1) {
        for (let dx = 0; dx < scale; dx += 1) {
          const di = ((y * scale + dy) * outSize + (x * scale + dx)) * 4;
          out[di] = r;
          out[di + 1] = g;
          out[di + 2] = b;
          out[di + 3] = a;
        }
      }
    }
  }

  const png = encodePng(outSize, outSize, out);
  const copy = new Uint8Array(png.byteLength);
  copy.set(png);
  return copy.buffer;
}
