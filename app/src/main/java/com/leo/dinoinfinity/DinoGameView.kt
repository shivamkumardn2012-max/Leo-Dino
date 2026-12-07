package com.leo.dinoinfinity

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.random.Random

class DinoGameView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val prefs = context.getSharedPreferences("dino_infinity", Context.MODE_PRIVATE)
    private var best = prefs.getInt("best", 0)
    private var coins = prefs.getInt("coins", 0)
    private var score = 0
    private var dinoY = 0f
    private var velocity = 0f
    private var jumping = false
    private var gameOver = false
    private var started = false
    private var paused = false
    private var speed = 8f
    private var frame = 0
    private var coinX = 0f
    private var coinY = 0f
    private var coinVisible = false
    private var obstacles = mutableListOf<RectF>()
    private var lastTime = 0L
    private val ground get() = height * .78f
    private val dinoSize get() = height * .12f

    init { isFocusable = true }

    private fun color(c: Int) { p.color = c; p.style = Paint.Style.FILL }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        c.drawColor(0xFF101827.toInt())
        color(0xFF1B2A41.toInt()); c.drawCircle(w*.82f,h*.18f,h*.07f,p)
        color(0xFF263B50.toInt()); c.drawRect(0f,ground,w,h,p)
        color(0xFF9FB3C8.toInt()); c.drawRect(0f,ground,w,ground+4,p)
        if (dinoY == 0f) dinoY = ground-dinoSize
        drawDino(c, w*.13f, dinoY)
        obstacles.forEach { color(0xFFFF7B54.toInt()); c.drawRoundRect(it,10f,10f,p) }
        if (coinVisible) { color(0xFFFFD166.toInt()); c.drawCircle(coinX,coinY, height*.025f,p); color(0xFFFFF1B8.toInt()); c.drawCircle(coinX,coinY,height*.012f,p) }
        p.textSize = h*.045f; color(0xFFFFFFFF.toInt())
        c.drawText("SCORE $score",w*.04f,h*.09f,p)
        c.drawText("BEST $best",w*.04f,h*.15f,p)
        c.drawText("COINS $coins",w*.78f,h*.09f,p)
        if (!started || gameOver || paused) {
            p.textAlign=Paint.Align.CENTER; p.textSize=h*.075f
            c.drawText(if(gameOver) "GAME OVER" else if(paused) "PAUSED" else "DINO INFINITY",w/2,h*.40f,p)
            p.textSize=h*.04f
            c.drawText(if(gameOver) "Tap to restart" else if(paused) "Tap to continue" else "Tap to jump • Collect coins • Avoid obstacles",w/2,h*.49f,p)
            p.textAlign=Paint.Align.LEFT
        }
        if (started && !gameOver && !paused) {
            val now=System.currentTimeMillis(); if(lastTime==0L) lastTime=now
            val dt=((now-lastTime).coerceAtMost(40L))/16f; lastTime=now
            update(w,h,dt)
            postInvalidateOnAnimation()
        } else lastTime=0L
    }

    private fun drawDino(c:Canvas,x:Float,y:Float) {
        val s=dinoSize
        color(0xFF67E8A5.toInt()); c.drawRoundRect(x,y+s*.2f,x+s*.72f,y+s,16f,16f,p)
        c.drawRoundRect(x+s*.42f,y,x+s*.95f,y+s*.55f,14f,14f,p)
        color(0xFF102027.toInt()); c.drawCircle(x+s*.79f,y+s*.18f,s*.045f,p)
        color(0xFF67E8A5.toInt()); c.drawRect(x+s*.12f,y+s*.82f,x+s*.25f,y+s*1.12f,p); c.drawRect(x+s*.53f,y+s*.82f,x+s*.66f,y+s*1.12f,p)
    }

    private fun update(w:Float,h:Float,dt:Float) {
        frame++; score += (dt*0.35f).toInt()
        speed = 8f + score/180f
        if (jumping) { dinoY += velocity*dt; velocity += 1.15f*dt; if(dinoY>=ground-dinoSize){dinoY=ground-dinoSize;jumping=false;velocity=0f} }
        if(frame%95==0) { val oh=h*(.09f+Random.nextFloat()*.07f); obstacles.add(RectF(w+20,ground-oh,w+oh*.55f,ground)) }
        obstacles.forEach { it.offset(-speed*dt,0f) }
        obstacles.removeAll { it.right<0 }
        if(!coinVisible && frame%145==0) { coinVisible=true; coinX=w+20; coinY=ground-h*.22f }
        if(coinVisible) { coinX-=speed*dt; if(coinX<0) coinVisible=false
            val dx=coinX-w*.13f-dinoSize*.45f; val dy=coinY-(dinoY+dinoSize*.5f)
            if(kotlin.math.abs(dx)<dinoSize*.65f && kotlin.math.abs(dy)<dinoSize*.7f) { coins++; prefs.edit().putInt("coins",coins).apply(); coinVisible=false }
        }
        val player=RectF(w*.13f, dinoY+dinoSize*.18f, w*.13f+dinoSize*.85f,dinoY+dinoSize)
        if(obstacles.any { RectF.intersects(player,it) }) { gameOver=true; best=max(best,score); prefs.edit().putInt("best",best).apply() }
        invalidate()
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        if(e.action==MotionEvent.ACTION_DOWN) {
            if(!started || gameOver) { started=true; gameOver=false; paused=false; score=0; frame=0; speed=8f; obstacles.clear(); dinoY=ground-dinoSize; coinVisible=false; invalidate(); return true }
            if(paused) paused=false
            else if(!jumping) { jumping=true; velocity=-22f }
            invalidate(); return true
        }
        return true
    }
}
