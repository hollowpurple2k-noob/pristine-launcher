package com.matharena

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setContentView(Arena(this))
    }
}

private data class Fighter(val name:String,val color:Int,var hp:Float=40f,var energy:Float=0f,
    var x:Float=0f,var y:Float=0f,var vx:Float=150f,var vy:Float=110f,
    var infinityUntil:Long=0,var blueUntil:Long=0,var auraUntil:Long=0,var burnTick:Long=0,var burnStacks:Int=0)
private data class Shot(var x:Float,var y:Float,var vx:Float,var vy:Float,var owner:Int,var end:Long)
private data class Spark(var x:Float,var y:Float,var vx:Float,var vy:Float,var life:Float,var color:Int)

private class Arena(context: android.content.Context):View(context) {
    private val p=Paint(3)
    private val g=Fighter("SATORU GOJO",Color.rgb(142,132,255))
    private val h=Fighter("HEATBLAST",Color.rgb(255,105,35),vx=-140f,vy=-100f)
    private val f=listOf(g,h)
    private val shots= mutableListOf<Shot>()
    private val sparks= mutableListOf<Spark>()
    private val rnd=Random.Default
    private var cx=0f; private var cy=0f; private var r=0f
    private var last=0L; private var frame=0; private var paused=false; private var help=false; private var winner=""
    private var message="WALL BOUNCES GENERATE ENERGY"; private var messageEnd=0L

    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        val now=System.currentTimeMillis()
        val dt=if(last==0L) .016f else ((now-last)/1000f).coerceIn(0f,.03f)
        last=now; cx=width/2f; cy=height*.53f; r=min(width*.34f,height*.39f)
        if(g.x==0f) reset()
        if(!paused&&winner.isEmpty()&&!help) step(dt,now)
        c.drawColor(Color.rgb(8,11,25))
        p.color=Color.rgb(19,24,43);p.strokeWidth=1f
        for(x in 0..width step 48)c.drawLine(x.toFloat(),0f,x.toFloat(),height.toFloat(),p)
        for(y in 0..height step 48)c.drawLine(0f,y.toFloat(),width.toFloat(),y.toFloat(),p)
        p.style=Paint.Style.STROKE;p.strokeWidth=5f;p.color=Color.argb(130,112,124,190);c.drawCircle(cx,cy,r,p)
        p.strokeWidth=1f;p.color=Color.argb(70,180,190,255);c.drawCircle(cx,cy,r-9,p);p.style=Paint.Style.FILL
        sparks.forEach { p.color=it.color;c.drawCircle(it.x,it.y,2f+it.life*3,p) }
        shots.forEach { p.color=Color.rgb(255,170,55);p.setShadowLayer(16f,0f,0f,p.color);c.drawCircle(it.x,it.y,9f,p);p.clearShadowLayer() }
        if(now<h.auraUntil){p.color=Color.argb(40,255,80,20);c.drawCircle(h.x,h.y,r*.18f,p);p.style=Paint.Style.STROKE;p.strokeWidth=3f;p.color=h.color;c.drawCircle(h.x,h.y,r*.18f,p);p.style=Paint.Style.FILL}
        f.forEachIndexed { i,v -> drawFighter(c,v,i,now) }
        hud(c,now)
        postInvalidateOnAnimation()
    }
    private fun reset(){
        g.x=cx-r*.48f;g.y=cy-r*.18f;g.vx=155f;g.vy=-105f
        h.x=cx+r*.48f;h.y=cy+r*.18f;h.vx=-145f;h.vy=115f
    }
    private fun step(dt:Float,now:Long){
        frame++
        f.forEachIndexed { i,v ->
            if(v.hp<=0)return@forEachIndexed
            if(frame%48==i*19){v.vx=(v.vx+rnd.nextFloat()*150-75).coerceIn(-250f,250f);v.vy=(v.vy+rnd.nextFloat()*150-75).coerceIn(-250f,250f)}
            if(i==1&&now<v.blueUntil){v.vx*=.08f;v.vy*=.08f}
            v.x+=v.vx*dt;v.y+=v.vy*dt
            val dx=v.x-cx;val dy=v.y-cy;val d=hypot(dx,dy)
            if(d>r-21){
                val nx=dx/d;val ny=dy/d;v.x=cx+nx*(r-21);v.y=cy+ny*(r-21)
                val dot=v.vx*nx+v.vy*ny;v.vx-=2*dot*nx;v.vy-=2*dot*ny
                v.vx+=rnd.nextFloat()*42-21;v.vy+=rnd.nextFloat()*42-21
                v.energy=(v.energy+1).coerceAtMost(15f)
                burst(v.x,v.y,v.color,8);say(if(i==0)"+1 CURSED ENERGY" else "+1 OMNI ENERGY",now)
                choose(v,1-i,now)
            }
            v.vx*=.999f;v.vy*=.999f
            if(hypot(v.vx,v.vy)<90){v.vx+=rnd.nextFloat()*50-25;v.vy+=rnd.nextFloat()*50-25}
        }
        val si=shots.iterator()
        while(si.hasNext()){
            val s=si.next();s.x+=s.vx*dt;s.y+=s.vy*dt
            val target=f[1-s.owner]
            if(hypot(s.x-target.x,s.y-target.y)<27&&target.hp>0){damage(target,15f,"FIREBALL",now);burst(s.x,s.y,h.color,20);si.remove()}
            else if(now>s.end)si.remove()
        }
        if(now<h.auraUntil&&hypot(g.x-h.x,g.y-h.y)<r*.18f&&now>h.burnTick){h.burnTick=now+1000;damage(g,2f*h.burnStacks,"EMBER BURN",now);h.burnStacks=(h.burnStacks+1).coerceAtMost(6)}
        val it=sparks.iterator()
        while(it.hasNext()){val s=it.next();s.x+=s.vx*dt;s.y+=s.vy*dt;s.life-=dt;if(s.life<=0)it.remove()}
        if(g.hp<=0)finish("HEATBLAST WINS")
        if(h.hp<=0)finish("GOJO WINS")
    }
    private fun choose(v:Fighter,targetIndex:Int,now:Long){
        val enemy=f[targetIndex];val d=hypot(enemy.x-v.x,enemy.y-v.y)
        if(v===h && now<g.blueUntil)return
        if(v===g){
            if(v.infinityUntil==Long.MAX_VALUE){
                if(v.energy>=6&&d<r*.9f){v.infinityUntil=0;v.energy-=6;damage(enemy,20f,"RED",now);burst(enemy.x,enemy.y,v.color,28);say("INFINITY ENDS — RED  −20",now)}
                else if(v.energy>=10&&d<r*.68f){v.infinityUntil=0;v.energy-=10;enemy.blueUntil=now+10000;enemy.vx*=.1f;enemy.vy*=.1f;burst(cx,cy,v.color,30);say("INFINITY ENDS — BLUE",now)}
                return
            }
            if(v.energy>=10&&d<r*.68f&&rnd.nextFloat()<.38f){v.energy-=10;enemy.blueUntil=now+10000;enemy.vx*=.1f;enemy.vy*=.1f;burst(cx,cy,v.color,30);say("BLUE — ENEMY PULLED TO CENTRE",now)}
            else if(v.energy>=4&&v.infinityUntil==0L&&rnd.nextFloat()<.38f){v.energy-=4;v.infinityUntil=Long.MAX_VALUE;burst(v.x,v.y,v.color,25);say("INFINITY — ATTACKS NEGATED",now)}
            else if(v.energy>=6&&d<r*.9f){v.energy-=6;damage(enemy,20f,"RED",now);burst(enemy.x,enemy.y,v.color,28);say("CURSED TECHNIQUE: RED  −20",now)}
        } else {
            if(v.energy>=10&&rnd.nextFloat()<.35f){v.energy-=10;v.auraUntil=now+3000;v.burnTick=now+1000;v.burnStacks=1;burst(v.x,v.y,v.color,28);say("OVERDRIVE — EMBER AURA",now)}
            else if(v.energy>=8){v.energy-=8;damage(g,10f,"SHOCKWAVE",now);burst(v.x,v.y,v.color,34);say("THERMAL SHOCKWAVE  −10",now)}
            else if(v.energy>=5&&d<r){v.energy-=5;val a=atan2(enemy.y-v.y,enemy.x-v.x);shots.add(Shot(v.x,v.y,cos(a)*420,sin(a)*420,1,now+2200));say("FIREBALL LAUNCHED",now)}
        }
    }
    private fun damage(v:Fighter,n:Float,label:String,now:Long){
        if(n<=0)return
        if(v===g&&g.infinityUntil==Long.MAX_VALUE){say("INFINITY BLOCKED THE HIT",now);return}
        v.hp=(v.hp-n).coerceAtLeast(0f);say("$label  −${n.toInt()} HP",now)
    }
    private fun finish(s:String){winner=s;message=s;messageEnd=Long.MAX_VALUE}
    private fun say(s:String,now:Long){message=s;messageEnd=now+1200}
    private fun burst(x:Float,y:Float,color:Int,n:Int){repeat(n){val a=rnd.nextFloat()*Math.PI*2;val speed=rnd.nextFloat()*190+30;sparks.add(Spark(x,y,cos(a).toFloat()*speed,sin(a).toFloat()*speed,.65f,color))}}
    private fun drawFighter(c:Canvas,v:Fighter,i:Int,now:Long){
        p.color=Color.argb(35,Color.red(v.color),Color.green(v.color),Color.blue(v.color));c.drawCircle(v.x,v.y,42f,p)
        p.color=v.color;c.drawCircle(v.x,v.y,19f,p)
        p.color=Color.WHITE;c.drawCircle(v.x-6,v.y-5,3f,p);c.drawCircle(v.x+6,v.y-5,3f,p)
        if(i==0){p.color=Color.rgb(30,27,64);c.drawRoundRect(v.x-20,v.y-13,v.x+20,v.y-3,5f,5f,p);p.color=Color.WHITE;c.drawRoundRect(v.x-16,v.y-11,v.x+16,v.y-6,3f,3f,p)}
        else{p.color=Color.YELLOW;c.drawCircle(v.x,v.y-19,8f,p);p.color=Color.RED;c.drawCircle(v.x,v.y-20,5f,p)}
        p.textAlign=Paint.Align.CENTER;p.textSize=10f;p.typeface=Typeface.DEFAULT_BOLD;p.color=Color.WHITE;c.drawText(if(i==0)"GOJO" else "HEAT",v.x,v.y+34,p)
        if(v.hp<=0){p.color=Color.argb(180,5,8,18);c.drawCircle(v.x,v.y,24f,p)}
    }
    private fun hud(c:Canvas,now:Long){
        p.textAlign=Paint.Align.LEFT;p.typeface=Typeface.DEFAULT_BOLD;p.textSize=17f;p.color=Color.WHITE;c.drawText("MATH ARENA",20f,27f,p)
        p.textSize=9f;p.color=Color.LTGRAY;c.drawText("ARENA 01  /  CIRCULAR SURVIVAL",20f,42f,p)
        playerHud(c,g,20f,63f,true);playerHud(c,h,width-210f,63f,false)
        p.textAlign=Paint.Align.CENTER;p.textSize=12f;p.color=Color.WHITE;c.drawText("VS",cx,29f,p)
        if(now<messageEnd){p.color=Color.argb(220,16,20,39);c.drawRoundRect(cx-130,height-48f,cx+130,height-23f,12f,12f,p);p.color=Color.WHITE;p.textSize=10f;c.drawText(message,cx,height-32f,p)}
        p.textAlign=Paint.Align.LEFT;p.textSize=9f;p.color=Color.LTGRAY;c.drawText("AI VS AI  •  WALL BOUNCES = +1 ENERGY",20f,height-12f,p)
        p.textAlign=Paint.Align.RIGHT;c.drawText("Ⅱ PAUSE     ? INFO",width-20f,height-12f,p)
        if(paused||help||winner.isNotEmpty()){
            p.color=Color.argb(225,4,7,18);c.drawRect(0f,0f,width.toFloat(),height.toFloat(),p)
            p.textAlign=Paint.Align.CENTER;p.textSize=28f;p.typeface=Typeface.DEFAULT_BOLD;p.color=Color.WHITE
            c.drawText(if(help)"HOW TO PLAY" else if(paused)"PAUSED" else winner,cx,cy-12,p)
            p.textSize=12f;p.typeface=Typeface.DEFAULT;p.color=Color.LTGRAY
            c.drawText(if(help)"Bounce off the wall to gain energy. AI chooses abilities automatically." else "Tap to "+if(winner.isEmpty())"resume" else "rematch",cx,cy+15,p)
            p.color=Color.rgb(100,90,255);c.drawRoundRect(cx-65,cy+34,cx+65,cy+70,18f,18f,p)
            p.color=Color.WHITE;p.textSize=12f;c.drawText(if(help)"GOT IT" else if(paused)"RESUME" else "REMATCH",cx,cy+57,p)
        }
    }
    private fun playerHud(c:Canvas,v:Fighter,x:Float,y:Float,left:Boolean){
        p.textAlign=if(left)Paint.Align.LEFT else Paint.Align.RIGHT;p.textSize=11f;p.typeface=Typeface.DEFAULT_BOLD;p.color=Color.WHITE;c.drawText(v.name,x,y,p)
        val bx=if(left)x else x-185;val by=y+9
        p.color=Color.DKGRAY;c.drawRoundRect(bx,by,bx+185,by+7,4f,4f,p)
        p.color=v.color;c.drawRoundRect(bx,by,bx+185*v.hp/40,by+7,4f,4f,p)
        p.textSize=8f;p.color=Color.LTGRAY;c.drawText("HP ${v.hp.toInt()}/40",x,by+20,p)
        p.color=Color.DKGRAY;c.drawRoundRect(bx,by+27,bx+185,by+32,3f,3f,p)
        p.color=v.color;c.drawRoundRect(bx,by+27,bx+185*v.energy/15,by+32,3f,3f,p)
        c.drawText((if(left)"CURSED" else "OMNI")+" ENERGY ${v.energy.toInt()}/15",x,by+44,p)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.action==MotionEvent.ACTION_DOWN){
            if(help){help=false;return true}
            if(paused){paused=false;return true}
            if(winner.isNotEmpty()){g.hp=40f;h.hp=40f;g.energy=0f;h.energy=0f;g.infinityUntil=0;g.blueUntil=0;h.blueUntil=0;h.auraUntil=0;h.burnStacks=0;shots.clear();sparks.clear();winner="";reset();return true}
            if(e.y>height-70&&e.x>width-160)help=true
            else if(e.y>height-70&&e.x<width/2)paused=true
            invalidate();return true
        }
        return true
    }
}
