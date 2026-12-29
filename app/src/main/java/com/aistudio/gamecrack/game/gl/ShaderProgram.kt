package com.aistudio.gamecrack.game.gl

import android.opengl.GLES20

class SmoothShaderProgram {

    val programId: Int

    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uColor: Int
    val uLightDir: Int
    val uSkyColor: Int
    val uGroundColor: Int
    val uSunColor: Int
    val uFogColor: Int
    val uCameraPos: Int
    val uShininess: Int
    val uSpecularStrength: Int
    val uRimStrength: Int
    val uEmissive: Int
    val uFogDensity: Int
    val uAlpha: Int
    val uWetness: Int

    val aPosition: Int
    val aNormal: Int

    init {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { id ->
            GLES20.glAttachShader(id, vertexShader)
            GLES20.glAttachShader(id, fragmentShader)
            GLES20.glLinkProgram(id)
            val status = IntArray(1)
            GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(id)
                GLES20.glDeleteProgram(id)
                throw IllegalStateException("Shader link failed: $log")
            }
        }
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uSkyColor = GLES20.glGetUniformLocation(programId, "uSkyColor")
        uGroundColor = GLES20.glGetUniformLocation(programId, "uGroundColor")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uShininess = GLES20.glGetUniformLocation(programId, "uShininess")
        uSpecularStrength = GLES20.glGetUniformLocation(programId, "uSpecularStrength")
        uRimStrength = GLES20.glGetUniformLocation(programId, "uRimStrength")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uAlpha = GLES20.glGetUniformLocation(programId, "uAlpha")
        uWetness = GLES20.glGetUniformLocation(programId, "uWetness")

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundColor;
            uniform vec3 uSunColor;
            uniform vec3 uFogColor;
            uniform vec3 uCameraPos;
            uniform float uShininess;
            uniform float uSpecularStrength;
            uniform float uRimStrength;
            uniform float uEmissive;
            uniform float uFogDensity;
            uniform float uAlpha;
            uniform float uWetness;

            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 H = normalize(L + V);

                // Smooth wrapped diffuse + hemisphere ambient
                float ndl = dot(N, L);
                float wrapDiffuse = clamp((ndl + 0.35) / 1.35, 0.0, 1.0);
                float smoothDiffuse = smoothstep(0.0, 1.0, wrapDiffuse);

                float hemiMix = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uGroundColor, uSkyColor, hemiMix);

                // Wetness boosts specular gloss & slightly darkens upward-facing surfaces during rain
                float upMask = clamp(N.y, 0.0, 1.0) * uWetness;
                vec3 baseColor = uColor * (1.0 - upMask * 0.18);
                float effShininess = mix(uShininess, max(uShininess, 84.0), upMask);
                float effSpec = uSpecularStrength + upMask * 0.65;

                float spec = pow(max(dot(N, H), 0.0), effShininess) * effSpec;

                float ndv = max(dot(N, V), 0.0);
                float rim = pow(1.0 - ndv, 3.0) * (uRimStrength + upMask * 0.22);

                vec3 lit = baseColor * (ambient * 0.72 + uSunColor * smoothDiffuse * 0.85)
                    + uSunColor * spec
                    + uSkyColor * rim
                    + baseColor * uEmissive;

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.65)), 0.0, 1.0);
                // Gentle filmic tone mapping keeps bright streets and character colors readable.
                vec3 graded = lit / (lit + vec3(1.0));
                graded = pow(max(graded, vec3(0.0)), vec3(0.94));
                float contrast = 1.035;
                graded = clamp((graded - 0.5) * contrast + 0.5, 0.0, 1.0);

                // Distance fog blends the scene softly into the sky without washing out nearby objects.
                vec3 finalColor = mix(graded, uFogColor, fogFactor);

                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """

        fun compileShader(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val compiled = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
            if (compiled[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(shader)
                GLES20.glDeleteShader(shader)
                throw IllegalStateException("Shader compile failed: $log")
            }
            return shader
        }
    }
}

class SkyGradientProgram {
    val programId: Int
    val aPosition: Int
    val uTopColor: Int
    val uHorizonColor: Int

    init {
        val vs = SmoothShaderProgram.compileShader(
            GLES20.GL_VERTEX_SHADER,
            """
            attribute vec2 aPosition;
            varying float vV;
            void main() {
                vV = aPosition.y * 0.5 + 0.5;
                gl_Position = vec4(aPosition, 0.999, 1.0);
            }
            """.trimIndent()
        )
        val fs = SmoothShaderProgram.compileShader(
            GLES20.GL_FRAGMENT_SHADER,
            """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            varying float vV;
            void main() {
                float t = smoothstep(0.18, 0.95, vV);
                gl_FragColor = vec4(mix(uHorizonColor, uTopColor, t), 1.0);
            }
            """.trimIndent()
        )
        programId = GLES20.glCreateProgram().also { id ->
            GLES20.glAttachShader(id, vs)
            GLES20.glAttachShader(id, fs)
            GLES20.glLinkProgram(id)
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uTopColor = GLES20.glGetUniformLocation(programId, "uTopColor")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
    }
}
