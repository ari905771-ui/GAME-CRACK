package com.aistudio.gamecrack.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 6
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun bindAndDraw(aPosition: Int, aNormal: Int) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, 24, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

object MeshBuilder {

    private fun MutableList<Float>.push(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float) {
        add(px); add(py); add(pz)
        add(nx); add(ny); add(nz)
    }

    private fun MutableList<Float>.quad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        push(ax, ay, az, nx, ny, nz)
        push(bx, by, bz, nx, ny, nz)
        push(cx, cy, cz, nx, ny, nz)
        push(ax, ay, az, nx, ny, nz)
        push(cx, cy, cz, nx, ny, nz)
        push(dx, dy, dz, nx, ny, nz)
    }

    fun createUnitBox(): GlMesh {
        val v = ArrayList<Float>(36 * 6)
        val s = 0.5f
        // Front (+Z)
        v.quad(-s, -s, s, s, -s, s, s, s, s, -s, s, s, 0f, 0f, 1f)
        // Back (-Z)
        v.quad(s, -s, -s, -s, -s, -s, -s, s, -s, s, s, -s, 0f, 0f, -1f)
        // Right (+X)
        v.quad(s, -s, s, s, -s, -s, s, s, -s, s, s, s, 1f, 0f, 0f)
        // Left (-X)
        v.quad(-s, -s, -s, -s, -s, s, -s, s, s, -s, s, -s, -1f, 0f, 0f)
        // Top (+Y)
        v.quad(-s, s, s, s, s, s, s, s, -s, -s, s, -s, 0f, 1f, 0f)
        // Bottom (-Y)
        v.quad(-s, -s, -s, s, -s, -s, s, -s, s, -s, -s, s, 0f, -1f, 0f)
        return GlMesh(v.toFloatArray())
    }

    fun createSmoothSphere(stacks: Int = 14, slices: Int = 18): GlMesh {
        val v = ArrayList<Float>(stacks * slices * 6 * 6)
        for (i in 0 until stacks) {
            val phi1 = (PI * i / stacks).toFloat()
            val phi2 = (PI * (i + 1) / stacks).toFloat()
            val y1 = cos(phi1)
            val r1 = sin(phi1)
            val y2 = cos(phi2)
            val r2 = sin(phi2)

            for (j in 0 until slices) {
                val theta1 = (2.0 * PI * j / slices).toFloat()
                val theta2 = (2.0 * PI * (j + 1) / slices).toFloat()

                val x11 = r1 * cos(theta1); val z11 = r1 * sin(theta1)
                val x12 = r1 * cos(theta2); val z12 = r1 * sin(theta2)
                val x21 = r2 * cos(theta1); val z21 = r2 * sin(theta1)
                val x22 = r2 * cos(theta2); val z22 = r2 * sin(theta2)

                // Triangle 1
                v.push(x11 * 0.5f, y1 * 0.5f, z11 * 0.5f, x11, y1, z11)
                v.push(x21 * 0.5f, y2 * 0.5f, z21 * 0.5f, x21, y2, z21)
                v.push(x22 * 0.5f, y2 * 0.5f, z22 * 0.5f, x22, y2, z22)
                // Triangle 2
                v.push(x11 * 0.5f, y1 * 0.5f, z11 * 0.5f, x11, y1, z11)
                v.push(x22 * 0.5f, y2 * 0.5f, z22 * 0.5f, x22, y2, z22)
                v.push(x12 * 0.5f, y1 * 0.5f, z12 * 0.5f, x12, y1, z12)
            }
        }
        return GlMesh(v.toFloatArray())
    }

    fun createSmoothCylinder(slices: Int = 16): GlMesh {
        val v = ArrayList<Float>()
        val h = 0.5f
        val r = 0.5f
        for (i in 0 until slices) {
            val a1 = (2.0 * PI * i / slices).toFloat()
            val a2 = (2.0 * PI * (i + 1) / slices).toFloat()
            val nx1 = cos(a1); val nz1 = sin(a1)
            val nx2 = cos(a2); val nz2 = sin(a2)
            val x1 = nx1 * r; val z1 = nz1 * r
            val x2 = nx2 * r; val z2 = nz2 * r

            // Side
            v.push(x1, -h, z1, nx1, 0f, nz1)
            v.push(x2, -h, z2, nx2, 0f, nz2)
            v.push(x2, h, z2, nx2, 0f, nz2)
            v.push(x1, -h, z1, nx1, 0f, nz1)
            v.push(x2, h, z2, nx2, 0f, nz2)
            v.push(x1, h, z1, nx1, 0f, nz1)

            // Top cap
            v.push(0f, h, 0f, 0f, 1f, 0f)
            v.push(x1, h, z1, 0f, 1f, 0f)
            v.push(x2, h, z2, 0f, 1f, 0f)
            // Bottom cap
            v.push(0f, -h, 0f, 0f, -1f, 0f)
            v.push(x2, -h, z2, 0f, -1f, 0f)
            v.push(x1, -h, z1, 0f, -1f, 0f)
        }
        return GlMesh(v.toFloatArray())
    }

    fun createPitchedRoof(): GlMesh {
        val v = ArrayList<Float>()
        val s = 0.58f
        val h = 0.55f
        // Front gable slope (+Z)
        v.push(-s, -0.5f, s, 0f, 0.7f, 0.7f)
        v.push(s, -0.5f, s, 0f, 0.7f, 0.7f)
        v.push(0f, h, 0f, 0f, 0.7f, 0.7f)
        // Back slope (-Z)
        v.push(s, -0.5f, -s, 0f, 0.7f, -0.7f)
        v.push(-s, -0.5f, -s, 0f, 0.7f, -0.7f)
        v.push(0f, h, 0f, 0f, 0.7f, -0.7f)
        // Right slope (+X)
        v.push(s, -0.5f, s, 0.7f, 0.7f, 0f)
        v.push(s, -0.5f, -s, 0.7f, 0.7f, 0f)
        v.push(0f, h, 0f, 0.7f, 0.7f, 0f)
        // Left slope (-X)
        v.push(-s, -0.5f, -s, -0.7f, 0.7f, 0f)
        v.push(-s, -0.5f, s, -0.7f, 0.7f, 0f)
        v.push(0f, h, 0f, -0.7f, 0.7f, 0f)
        return GlMesh(v.toFloatArray())
    }

    fun createDisc(slices: Int = 20): GlMesh {
        val v = ArrayList<Float>()
        for (i in 0 until slices) {
            val a1 = (2.0 * PI * i / slices).toFloat()
            val a2 = (2.0 * PI * (i + 1) / slices).toFloat()
            v.push(0f, 0f, 0f, 0f, 1f, 0f)
            v.push(cos(a1) * 0.5f, 0f, sin(a1) * 0.5f, 0f, 1f, 0f)
            v.push(cos(a2) * 0.5f, 0f, sin(a2) * 0.5f, 0f, 1f, 0f)
        }
        return GlMesh(v.toFloatArray())
    }
}
