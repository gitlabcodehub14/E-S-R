package com.example.client.engine.gl

import android.opengl.GLES20
import android.util.Log

object ShaderUtils {
    const val VERTEX_SHADER = """
        attribute vec4 a_Position;
        attribute vec3 a_Normal;
        attribute vec4 a_Color;

        uniform mat4 u_MVPMatrix;
        uniform mat4 u_ModelMatrix;
        uniform mat4 u_NormalMatrix;

        varying vec3 v_Position;
        varying vec3 v_Normal;
        varying vec4 v_Color;

        void main() {
            v_Position = vec3(u_ModelMatrix * a_Position);
            v_Normal = normalize(vec3(u_NormalMatrix * vec4(a_Normal, 0.0)));
            v_Color = a_Color;
            gl_Position = u_MVPMatrix * a_Position;
        }
    """

    const val FRAGMENT_SHADER = """
        precision mediump float;

        varying vec3 v_Position;
        varying vec3 v_Normal;
        varying vec4 v_Color;

        uniform vec4 u_ColorTint;
        uniform int u_MaterialType;
        uniform int u_DarkMode;
        uniform int u_VisualStyle;
        uniform float u_Time;

        float hash(vec2 p) {
            return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
        }

        float noise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            vec2 u = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash(i + vec2(0.0, 0.0)), hash(i + vec2(1.0, 0.0)), u.x),
                mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
                u.y
            );
        }

        void main() {
            vec3 baseColor = v_Color.rgb * u_ColorTint.rgb;
            float alpha = v_Color.a * u_ColorTint.a;

            if (u_MaterialType == 1) {
                // Warm Olive-Moss Low-Poly Meadow Grass
                float n1 = noise(v_Position.xz * 0.75);
                float n2 = noise(v_Position.xz * 2.8);
                float speck = hash(floor(v_Position.xz * 12.0));
                if (u_DarkMode == 1) {
                    vec3 grassDark = vec3(0.20, 0.25, 0.10);
                    vec3 grassMid = vec3(0.28, 0.34, 0.14);
                    vec3 grassSpec = vec3(0.35, 0.40, 0.16);
                    baseColor = mix(grassDark, grassMid, n1 * 0.65 + n2 * 0.35);
                    baseColor = mix(baseColor, grassSpec, step(0.80, speck) * 0.40);
                } else {
                    vec3 grassDark = vec3(0.31, 0.39, 0.12);
                    vec3 grassMid = vec3(0.42, 0.50, 0.16);
                    vec3 grassSpec = vec3(0.51, 0.57, 0.20);
                    baseColor = mix(grassDark, grassMid, n1 * 0.65 + n2 * 0.35);
                    baseColor = mix(baseColor, grassSpec, step(0.76, speck) * 0.45);
                }
            } else if (u_MaterialType == 2) {
                // Dusty Taupe Dirt & Scattered Gravel Pebble Road
                float n1 = noise(v_Position.xz * 1.4);
                float n2 = noise(v_Position.xz * 5.2);
                float pebbleHash = hash(floor(v_Position.xz * 6.5));
                vec3 dirtDark = vec3(0.41, 0.37, 0.29);
                vec3 dirtLight = vec3(0.53, 0.48, 0.39);
                vec3 pebbleCol = vec3(0.60, 0.56, 0.48);
                baseColor = mix(dirtDark, dirtLight, n1 * 0.6 + n2 * 0.4);
                baseColor = mix(baseColor, pebbleCol, step(0.84, pebbleHash) * 0.55);
            } else if (u_MaterialType == 3) {
                // Crisp Medieval Ashlar Stone Block Walls
                vec2 brickUv = vec2(v_Position.x + v_Position.z, v_Position.y) * 1.75;
                float row = floor(brickUv.y);
                vec2 cell = vec2(brickUv.x + mod(row, 2.0) * 0.5, brickUv.y);
                vec2 f = fract(cell);
                float mortar = step(0.06, f.x) * step(0.08, f.y);
                float tone = hash(floor(cell));
                vec3 stoneCol = mix(vec3(0.42, 0.44, 0.46), vec3(0.58, 0.60, 0.61), tone);
                vec3 mortarCol = vec3(0.28, 0.30, 0.31);
                baseColor = mix(mortarCol, stoneCol, mortar);
            } else if (u_MaterialType == 4) {
                // Rippled Steel-Blue Pond Water + 2020+ Caustic Shimmer
                float w1 = sin(v_Position.x * 3.1 + u_Time * 1.8) * cos(v_Position.z * 3.3 - u_Time * 1.4);
                float w2 = noise(v_Position.xz * 4.5 + vec2(u_Time * 0.35, -u_Time * 0.25));
                float glint = (u_VisualStyle >= 1) ? pow(clamp(w1 * 0.5 + 0.5, 0.0, 1.0), 6.0) * 0.28 : 0.0;
                vec3 deepWater = (u_DarkMode == 1) ? vec3(0.28, 0.12, 0.14) : vec3(0.30, 0.44, 0.66);
                vec3 crestWater = (u_DarkMode == 1) ? vec3(0.48, 0.20, 0.22) : vec3(0.47, 0.64, 0.86);
                baseColor = mix(deepWater, crestWater, clamp(w1 * 0.25 + w2 * 0.65 + 0.15, 0.0, 1.0));
                baseColor += vec3(0.22, 0.28, 0.35) * glint;
            } else if (u_MaterialType == 5) {
                // Textured Bark / Faceted Boulder / Foliage Grain
                float n = noise(v_Position.xz * 4.2 + v_Position.y * 3.0);
                baseColor = baseColor * (0.84 + 0.28 * n);
            } else if (u_MaterialType == 6) {
                // Northern Wilderness Charred Ash & Cracked Earth
                float n = noise(v_Position.xz * 2.2);
                float crack = abs(noise(v_Position.xz * 6.0) - 0.5);
                vec3 ash = mix(vec3(0.18, 0.15, 0.14), vec3(0.28, 0.22, 0.20), n);
                vec3 ember = vec3(0.45, 0.16, 0.09);
                baseColor = mix(ember, ash, smoothstep(0.03, 0.10, crack));
            } else if (u_MaterialType == 7) {
                // Oak Wood Plank Floor / Counter / Crates
                float plank = fract(v_Position.x * 1.6);
                float grain = noise(vec2(v_Position.x * 14.0, v_Position.z * 2.5));
                float seam = step(0.06, plank);
                vec3 wood = mix(vec3(0.43, 0.31, 0.18), vec3(0.56, 0.42, 0.26), grain);
                baseColor = mix(vec3(0.24, 0.16, 0.09), wood, seam);
            } else if (u_MaterialType == 8) {
                // Pitched Wooden Roof Shingles
                float row = floor((v_Position.y + abs(v_Position.x) * 0.15) * 4.5);
                float col = floor((v_Position.x + v_Position.z) * 3.0 + mod(row, 2.0) * 0.5);
                float shade = hash(vec2(col, row));
                float seamY = step(0.10, fract((v_Position.y + abs(v_Position.x) * 0.15) * 4.5));
                vec3 shingle = mix(vec3(0.32, 0.26, 0.19), vec3(0.45, 0.37, 0.27), shade);
                baseColor = mix(vec3(0.19, 0.15, 0.11), shingle, seamY);
            } else if (u_MaterialType == 9) {
                // Warm Cream Tudor Plaster
                float n = noise(v_Position.xy * 3.2 + v_Position.z * 3.2);
                baseColor = mix(vec3(0.69, 0.65, 0.56), vec3(0.81, 0.77, 0.67), n);
            } else if (u_MaterialType == 10) {
                // Interior Bank Checkerboard Stone Tiles
                float cx = mod(floor(v_Position.x * 1.2), 2.0);
                float cz = mod(floor(v_Position.z * 1.2), 2.0);
                float checker = abs(cx - cz);
                vec3 tileA = vec3(0.48, 0.46, 0.44);
                vec3 tileB = vec3(0.60, 0.58, 0.56);
                baseColor = mix(tileA, tileB, checker);
            }

            // Sun + 2020+ Specular Rim Lighting modulated by u_VisualStyle
            vec3 sunDir = normalize(vec3(0.55, 1.0, 0.48));
            vec3 normal = normalize(v_Normal);
            float diffuse = max(dot(normal, sunDir), 0.0);
            float ambient = (u_VisualStyle == 2) ? 0.36 : 0.45;
            float rimLight = max(dot(normal, normalize(vec3(-0.5, 0.35, -0.5))), 0.0);
            vec3 rimTint = vec3(1.0, 0.96, 0.88);
            float rimWeight = 0.12;
            if (u_VisualStyle == 1) {
                rimWeight = 0.22;
                rimTint = vec3(1.0, 0.95, 0.78);
            } else if (u_VisualStyle == 2) {
                rimWeight = 0.25;
                rimTint = vec3(1.0, 0.66, 0.32);
            } else if (u_VisualStyle == 3) {
                rimWeight = 0.28;
                rimTint = vec3(0.46, 0.78, 1.0);
            }

            vec3 litColor = baseColor * (ambient + diffuse * 0.66) + baseColor * rimTint * (rimLight * rimWeight);

            // Subtle horizon distance fade into sky backdrop
            float distFromCenter = length(v_Position.xz);
            float fog = smoothstep(32.0, 52.0, distFromCenter);
            vec3 skyVoid = vec3(0.02, 0.02, 0.03);
            if (u_DarkMode == 1) skyVoid = vec3(0.05, 0.02, 0.03);
            else if (u_VisualStyle == 2) skyVoid = vec3(0.06, 0.04, 0.03);
            else if (u_VisualStyle == 3) skyVoid = vec3(0.02, 0.04, 0.08);
            litColor = mix(litColor, skyVoid, fog * 0.85);

            gl_FragColor = vec4(clamp(litColor, 0.0, 1.0), alpha);
        }
    """

    fun compileShader(type: Int, shaderCode: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, shaderCode)
        GLES20.glCompileShader(shader)

        val compileStatus = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            Log.e("ShaderUtils", "Shader compilation error: $log")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    fun createProgram(vertexShaderCode: String, fragmentShaderCode: String): Int {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)
        if (vertexShader == 0 || fragmentShader == 0) return 0

        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            Log.e("ShaderUtils", "Program linking error: $log")
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }
}
