package com.leo.dinoinfinity

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

class DinoGameView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val prefs = context.getSharedPreferences("dino_infinity", Context.MODE_PRIVATE)
    private var best = prefs.getInt("best", 0)
    private var coins = prefs.getInt("coins", 0)
    private var dinoSkin = prefs.getInt("dino_skin", 0)
    private var coinSkin = prefs.getInt("coin_skin", 0)
    private val dinoColors = intArrayOf(0xFF67E8A5.toInt(), 0xFFFFD166.toInt(), 0xFF72DDF5.toInt(), 0xFFFF795F.toInt(), 0xFFB69CFF.toInt())
    private val coinColors = intArrayOf(0xFFFFD166.toInt(), 0xFF65D9FF.toInt(), 0xFFFF80C0.toInt(), 0xFFFF6B6B.toInt(), 0xFFB69CFF.toInt())
    private val dinoNames = arrayOf("Classic", "Golden", "Ice", "Fire", "Galaxy")
    private val coinNames = arrayOf("Gold", "Diamond", "Pink", "Ruby", "Cosmic")
    private val dinoCosts = intArrayOf(0, 80, 150, 250, 400)
    private val coinCosts = intArrayOf(0, 60, 100, 180, 300)
    private val ownedDinos = prefs.getString("owned_dinos", "0")!!.split(",").mapNotNull { it.toIntOrNull() }.toMutableSet()
    private val ownedCoins = prefs.getString("owned_coins", "0")!!.split(",").mapNotNull { it.toIntOrNull() }.toMutableSet()
    private var score = 0
    private var dinoY = 0f
    private var velocity = 0f
    private var jumping = false
    private var gameOver = false
    private var started = false
    private var shopOpen = false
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

    private fun fill(c: Int) { p.color = c; p.style = Paint.Style.FILL }
    private fun text(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int = 0xFFFFFFFF.toInt(), center: Boolean = false) {
        fill(color); p.textSize = size; p.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        c.drawText(value, x, y, p); p.textAlign = Paint.Align.LEFT
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        c.drawColor(0xFF101827.toInt())
        if (shopOpen) { drawShop(c, w, h); return }
        fill(0xFF1B2A41.toInt()); c.drawCircle(w*.82f,h*.18f,h*.07f,p)
        fill(0xFF263B50.toInt()); c.drawRect(0f,ground,w,h,p)
        fill(0xFF9FB3C8.toInt()); c.drawRect(0f,ground,w,ground+4,p)
        if (dinoY == 0f) dinoY = ground-dinoSize
        drawDino(c, w*.13f, dinoY)
        obstacles.forEach { fill(0xFFFF7B54.toInt()); c.drawRoundRect(it,10f,10f,p) }
        if (coinVisible) drawCoin(c, coinX, coinY)
        text(c,"SCORE $score",w*.04f,h*.09f,h*.045f)
        text(c,"BEST $best",w*.04f,h*.15f,h*.04f)
        text(c,"🪙 $coins",w*.70f,h*.09f,h*.045f,0xFFFFD166.toInt())
        fill(0xFF31506A.toInt()); c.drawRoundRect(w*.84f,h*.035f,w*.97f,h*.13f,14f,14f,p)
        text(c,"SHOP",w*.905f,h*.095f,h*.035f,0xFFFFFFFF.toInt(),true)
        if (!started || gameOver) {
            text(c,if(gameOver) "GAME OVER" else "LEO DINO",w/2,h*.40f,h*.075f,0xFFFFFFFF.toInt(),true)
            text(c,if(gameOver) "Tap to restart" else "Tap to play • Jump • Collect coins",w/2,h*.49f,h*.04f,0xFFFFFFFF.toInt(),true)
        }
        if (started && !gameOver) {
            val now=System.currentTimeMillis(); if(lastTime==0L) lastTime=now
            val dt=((now-lastTime).coerceAtMost(40L))/16f; lastTime=now
            update(w,h,dt)
            postInvalidateOnAnimation()
        } else lastTime=0L
    }

    private fun drawDino(c: Canvas, x: Float, y: Float) {
        val s=dinoSize; fill(dinoColors[dinoSkin])
        c.drawRoundRect(x,y+s*.2f,x+s*.72f,y+s,16f,16f,p)
        c.drawRoundRect(x+s*.42f,y,x+s*.95f,y+s*.55f,14f,14f,p)
        fill(0xFF102027.toInt()); c.drawCircle(x+s*.79f,y+s*.18f,s*.045f,p)
        fill(dinoColors[dinoSkin]); c.drawRect(x+s*.12f,y+s*.82f,x+s*.25f,y+s*1.12f,p); c.drawRect(x+s*.53f,y+s*.82f,x+s*.66f,y+s*1.12f,p)
    }

    private fun drawCoin(c: Canvas, x: Float, y: Float) {
        fill(coinColors[coinSkin]); c.drawCircle(x,y,height*.027f,p)
        fill(0xFFFFF1B8.toInt()); c.drawCircle(x,y,height*.012f,p)
    }

    private fun drawShop(c: Canvas, w: Float, h: Float) {
        c.drawColor(0xFF101827.toInt())
        text(c,"DINO & COIN CUSTOM SHOP",w/2,h*.13f,h*.065f,0xFF8DF2C2.toInt(),true)
        text(c,"Your coins: $coins",w/2,h*.22f,h*.045f,0xFFFFD166.toInt(),true)
        text(c,"DINOSAUR SKINS",w*.05f,h*.34f,h*.04f)
        val cardW=w*.17f
        for(i in dinoNames.indices) {
            val left=w*.035f+i*(w*.19f); val top=h*.39f
            fill(if(i==dinoSkin) 0xFF286B58.toInt() else 0xFF20364C.toInt())
            c.drawRoundRect(left,top,left+cardW,top+h*.22f,14f,14f,p)
            fill(dinoColors[i]); c.drawCircle(left+cardW/2,top+h*.075f,h*.035f,p)
            text(c,dinoNames[i],left+cardW/2,top+h*.14f,h*.03f,0xFFFFFFFF.toInt(),true)
            val owned=ownedDinos.contains(i)
            text(c,if(i==dinoSkin) "SELECTED" else if(owned) "SELECT" else "🪙 ${dinoCosts[i]}",left+cardW/2,top+h*.195f,h*.027f,0xFFFFD166.toInt(),true)
        }
        text(c,"COIN DESIGNS",w*.05f,h*.70f,h*.04f)
        for(i in coinNames.indices) {
            val left=w*.035f+i*(w*.19f); val top=h*.75f
            fill(if(i==coinSkin) 0xFF286B58.toInt() else 0xFF20364C.toInt())
            c.drawRoundRect(left,top,left+cardW,top+h*.17f,14f,14f,p)
            fill(coinColors[i]); c.drawCircle(left+cardW/2,top+h*.055f,h*.028f,p)
            text(c,coinNames[i],left+cardW/2,top+h*.11f,h*.027f,0xFFFFFFFF.toInt(),true)
            val owned=ownedCoins.contains(i)
            text(c,if(i==coinSkin) "SELECTED" else if(owned) "SELECT" else "🪙 ${coinCosts[i]}",left+cardW/2,top+h*.15f,h*.025f,0xFFFFD166.toInt(),true)
        }
        text(c,"Tap a card to unlock/select • Tap BACK to return",w/2,h*.97f,h*.032f,0xFFB8C9D9.toInt(),true)
        fill(0xFF31506A.toInt()); c.drawRoundRect(w*.86f,h*.025f,w*.97f,h*.12f,12f,12f,p)
        text(c,"BACK",w*.915f,h*.085f,h*.032f,0xFFFFFFFF.toInt(),true)
    }

    private fun update(w:Float,h:Float,dt:Float) {
        frame++; score += (dt*0.35f).toInt(); speed = 8f + score/180f
        if (jumping) { dinoY += velocity*dt; velocity += 1.15f*dt; if(dinoY>=ground-dinoSize){dinoY=ground-dinoSize;jumping=false;velocity=0f} }
        if(frame%95==0) { val oh=h*(.09f+Random.nextFloat()*.07f); obstacles.add(RectF(w+20,ground-oh,w+oh*.55f,ground)) }
        obstacles.forEach { it.offset(-speed*dt,0f) }; obstacles.removeAll { it.right<0 }
        if(!coinVisible && frame%145==0) { coinVisible=true; coinX=w+20; coinY=ground-h*.22f }
        if(coinVisible) { coinX-=speed*dt; if(coinX<0) coinVisible=false
            val dx=coinX-w*.13f-dinoSize*.45f; val dy=coinY-(dinoY+dinoSize*.5f)
            if(abs(dx)<dinoSize*.65f && abs(dy)<dinoSize*.7f) { coins++; prefs.edit().putInt("coins",coins).apply(); coinVisible=false }
        }
        val player=RectF(w*.13f,dinoY+dinoSize*.18f,w*.13f+dinoSize*.85f,dinoY+dinoSize)
        if(obstacles.any { RectF.intersects(player,it) }) { gameOver=true; best=max(best,score); prefs.edit().putInt("best",best).apply() }
        invalidate()
    }

    private fun selectDino(i:Int) {
        if(ownedDinos.contains(i)) dinoSkin=i else if(coins>=dinoCosts[i]) { coins-=dinoCosts[i]; ownedDinos.add(i); dinoSkin=i }
        prefs.edit().putInt("coins",coins).putInt("dino_skin",dinoSkin).putString("owned_dinos",ownedDinos.joinToString(",")).apply()
    }
    private fun selectCoin(i:Int) {
        if(ownedCoins.contains(i)) coinSkin=i else if(coins>=coinCosts[i]) { coins-=coinCosts[i]; ownedCoins.add(i); coinSkin=i }
        prefs.edit().putInt("coins",coins).putInt("coin_skin",coinSkin).putString("owned_coins",ownedCoins.joinToString(",")).apply()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(e.action!=MotionEvent.ACTION_DOWN) return true
        val w=width.toFloat(); val h=height.toFloat()
        if(shopOpen) {
            if(e.x>w*.84f && e.y<h*.14f) shopOpen=false
            else if(e.y in (h*.36f)..(h*.63f)) { val i=((e.x-w*.035f)/(w*.19f)).toInt(); if(i in dinoNames.indices) selectDino(i) }
            else if(e.y in (h*.70f)..(h*.94f)) { val i=((e.x-w*.035f)/(w*.19f)).toInt(); if(i in coinNames.indices) selectCoin(i) }
            invalidate(); return true
        }
        if(e.x>w*.82f && e.y<h*.16f) { shopOpen=true; invalidate(); return true }
        if(!started || gameOver) { started=true; gameOver=false; score=0; frame=0; speed=8f; obstacles.clear(); dinoY=ground-dinoSize; coinVisible=false; invalidate(); return true }
        if(!jumping) { jumping=true; velocity=-22f }
        invalidate(); return true
    }
}
