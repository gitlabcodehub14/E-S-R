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
                // Procedural Eldergen Grass Terrain with noise & blade speckling
                float n1 = noise(v_Position.xz * 0.9);
                float n2 = noise(v_Position.xz * 3.5);
                float speck = hash(floor(v_Position.xz * 14.0));
                if (u_DarkMode == 1) {
                    vec3 grassDark = vec3(0.14, 0.22, 0.13);
                    vec3 grassMid = vec3(0.22, 0.31, 0.17);
                    vec3 grassSpec = vec3(0.28, 0.34, 0.18);
                    baseColor = mix(grassDark, grassMid, n1 * 0.7 + n2 * 0.3);
                    baseColor = mix(baseColor, grassSpec, step(0.78, speck) * 0.45);
                } else {
                    vec3 grassDark = vec3(0.16, 0.44, 0.14);
                    vec3 grassMid = vec3(0.28, 0.58, 0.19);
                    vec3 grassSpec = vec3(0.38, 0.66, 0.22);
                    baseColor = mix(grassDark, grassMid, n1 * 0.65 + n2 * 0.35);
                    baseColor = mix(baseColor, grassSpec, step(0.75, speck) * 0.45);
                }
            } else if (u_MaterialType == 2) {
                // Procedural Cobblestone Dirt Path
                vec2 uv = v_Position.xz * 1.8;
                float row = floor(uv.y);
                vec2 cell = vec2(uv.x + mod(row, 2.0) * 0.5, uv.y);
                vec2 tileId = floor(cell);
                vec2 tileUv = fract(cell) - 0.5;
                float stoneDist = max(abs(tileUv.x), abs(tileUv.y));
                float stoneVar = hash(tileId);
                float dirtNoise = noise(v_Position.xz * 6.0);
                vec3 dirtColor = mix(vec3(0.38, 0.28, 0.18), vec3(0.48, 0.36, 0.24), dirtNoise);
                vec3 cobbleColor = mix(vec3(0.46, 0.43, 0.39), vec3(0.60, 0.56, 0.50), stoneVar);
                float isStone = 1.0 - smoothstep(0.32, 0.42, stoneDist + (dirtNoise - 0.5) * 0.08);
                baseColor = mix(dirtColor, cobbleColor, isStone);
            } else if (u_MaterialType == 3) {
                // Procedural Medieval Castle Stone Masonry
                vec2 brickUv = vec2(v_Position.x + v_Position.z, v_Position.y) * 1.6;
                float row = floor(brickUv.y);
                vec2 cell = vec2(brickUv.x + mod(row, 2.0) * 0.5, brickUv.y);
                vec2 f = fract(cell);
                float mortar = step(0.08, f.x) * step(0.10, f.y);
                float tone = hash(floor(cell));
                vec3 stoneCol = mix(vec3(0.36, 0.38, 0.41), vec3(0.54, 0.56, 0.58), tone);
                vec3 mortarCol = vec3(0.22, 0.23, 0.25);
                baseColor = mix(mortarCol, stoneCol, mortar);
            } else if (u_MaterialType == 4) {
                // Animated Shimmering Water Plane
                float wave = sin(v_Position.x * 2.5 + u_Time * 2.0) * cos(v_Position.z * 2.5 - u_Time * 1.5);
                vec3 deepWater = (u_DarkMode == 1) ? vec3(0.25, 0.06, 0.08) : vec3(0.08, 0.32, 0.62);
                vec3 crestWater = (u_DarkMode == 1) ? vec3(0.45, 0.14, 0.16) : vec3(0.22, 0.58, 0.88);
                baseColor = mix(deepWater, crestWater, wave * 0.5 + 0.5);
            } else if (u_MaterialType == 5) {
                // Textured Rock / Foliage / Bark micro-noise
                float n = noise(v_Position.xz * 4.5 + v_Position.y * 3.0);
                baseColor = baseColor * (0.82 + 0.32 * n);
            } else if (u_MaterialType == 6) {
                // Northern Wilderness Charred Ash & Cracked Earth
                float n = noise(v_Position.xz * 2.2);
                float crack = abs(noise(v_Position.xz * 6.0) - 0.5);
                vec3 ash = mix(vec3(0.16, 0.14, 0.14), vec3(0.26, 0.21, 0.20), n);
                vec3 ember = vec3(0.42, 0.14, 0.08);
                baseColor = mix(ember, ash, smoothstep(0.03, 0.10, crack));
            } else if (u_MaterialType == 7) {
                // POH Oak Wood Plank Floor
                float plank = fract(v_Position.x * 1.4);
                float grain = noise(vec2(v_Position.x * 14.0, v_Position.z * 2.0));
                float seam = step(0.05, plank);
                vec3 wood = mix(vec3(0.44, 0.29, 0.16), vec3(0.56, 0.38, 0.22), grain);
                baseColor = mix(vec3(0.22, 0.14, 0.08), wood, seam);
            }

            // Directional Sunlight & Shading
            vec3 sunDir = normalize(vec3(0.65, 1.0, 0.55));
            vec3 normal = normalize(v_Normal);
            float diffuse = max(dot(normal, sunDir), 0.0);
            float ambient = 0.36;
            float rimLight = max(dot(normal, normalize(vec3(-0.5, 0.3, -0.6))), 0.0) * 0.16;

            vec3 litColor = baseColor * (ambient + diffuse * 0.76 + rimLight);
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
