package com.matharena

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        setContentView(MathArenaView(this))
    }
}

private data class CharacterSpec(val key:String,val name:String,val energy:String,val color:Int)
private val GOJO = CharacterSpec("gojo","SATORU GOJO","CURSED",Color.rgb(169,154,255))
private val HEAT = CharacterSpec("heat","HEATBLAST","OMNI",Color.rgb(255,120,63))
private data class Fighter(val spec:CharacterSpec,var hp:Float=40f,var energy:Float=0f,
    var x:Float=0f,var y:Float=0f,var vx:Float=150f,var vy:Float=110f,
    var shield:Boolean=false,var stun:Float=0f,var aura:Float=0f,var burnAt:Long=0L,var burnStacks:Int=1)
private data class Projectile(var x:Float,var y:Float,var vx:Float,var vy:Float,var owner:Int,var damage:Float,var life:Float)
private data class Particle(var x:Float,var y:Float,var vx:Float,var vy:Float,var life:Float,var color:Int)
private data class FeedMessage(val text:String,val color:Int,val born:Long)

private class MathArenaView(context:android.content.Context):View(context) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val random=Random.Default
    private var screen=0 // home, character select, match
    private val picks=arrayOf(GOJO,HEAT)
    private val fighters= mutableListOf<Fighter>()
    private val projectiles= mutableListOf<Projectile>()
    private val particles= mutableListOf<Particle>()
    private val messages= mutableListOf<FeedMessage>()
    private var cx=0f;private var cy=0f;private var radius=0f
    private var last=0L;private var frame=0
    private var paused=false;private var winner=""
    private var showInfo=false

    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        cx=width/2f;cy=height*.53f;radius=min(min(width*.44f,height*.43f),420f)
        val now=System.currentTimeMillis()
        val dt=if(last==0L).016f else ((now-last)/1000f).coerceIn(0f,.035f)
        last=now
        when(screen){
            0->drawHome(canvas)
            1->drawSelect(canvas)
            else->{
                if(!paused&&winner.isEmpty())update(dt,now)
                drawMatch(canvas,now)
            }
        }
        postInvalidateOnAnimation()
    }

    private fun background(c:Canvas){
        c.drawColor(Color.rgb(8,11,22))
        paint.color=Color.rgb(19,27,46);paint.strokeWidth=1f
        for(x in 0..width step 48)c.drawLine(x.toFloat(),0f,x.toFloat(),height.toFloat(),paint)
        for(y in 0..height step 48)c.drawLine(0f,y.toFloat(),width.toFloat(),y.toFloat(),paint)
    }
    private fun text(c:Canvas,s:String,x:Float,y:Float,size:Float,color:Int,bold:Boolean=true,align:Paint.Align=Paint.Align.CENTER){
        paint.color=color;paint.textSize=size;paint.textAlign=align;paint.typeface=if(bold)Typeface.create("sans-serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL);paint.clearShadowLayer();c.drawText(s,x,y,paint)
    }
    private fun button(c:Canvas,label:String,x:Float,y:Float,w:Float,h:Float,filled:Boolean=true){
        paint.color=if(filled)Color.rgb(112,96,225) else Color.rgb(34,45,69)
        c.drawRoundRect(x-w/2,y-h/2,x+w/2,y+h/2,12f,12f,paint)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=1.5f;paint.color=Color.rgb(120,130,170);c.drawRoundRect(x-w/2,y-h/2,x+w/2,y+h/2,12f,12f,paint);paint.style=Paint.Style.FILL
        text(c,label,x,y+5,13f,Color.WHITE)
    }
    private fun drawHome(c:Canvas){
        background(c)
        text(c,"MATH",cx,cy-65,52f,Color.WHITE)
        text(c,"ARENA",cx,cy-10,52f,GOJO.color)
        text(c,"BLOCK-BY-BLOCK BATTLE SIMULATOR",cx,cy+28,10f,Color.LTGRAY,false)
        button(c,"PLAY ARENA",cx,cy+105,190f,52f)
        text(c,"GOJO  ×  HEATBLAST",cx,height-35f,11f,Color.GRAY,false)
    }
    private fun drawSelect(c:Canvas){
        background(c)
        text(c,"CHOOSE YOUR FIGHTERS",cx,55f,25f,Color.WHITE)
        text(c,"Tap a card to switch between the two pre-made characters",cx,80f,11f,Color.LTGRAY,false)
        val cardW=min(width*.41f,300f);val cardH=height*.43f;val gap=14f
        picks.forEachIndexed{i,spec->
            val x=cx+(if(i==0)-1 else 1)*(cardW/2+gap/2);val y=cy-8f
            paint.color=Color.rgb(19,28,47);c.drawRoundRect(x-cardW/2,y-cardH/2,x+cardW/2,y+cardH/2,18f,18f,paint)
            paint.style=Paint.Style.STROKE;paint.strokeWidth=if(i==0)2f else 1f;paint.color=spec.color;c.drawRoundRect(x-cardW/2,y-cardH/2,x+cardW/2,y+cardH/2,18f,18f,paint);paint.style=Paint.Style.FILL
            text(c,if(i==0)"FIGHTER 01" else "FIGHTER 02",x,y-cardH/2+28f,11f,Color.LTGRAY)
            drawBlockCharacter(c,x,y-5f,spec)
            text(c,spec.name,x,y+cardH/2-40f,if(width<500)13f else 17f,Color.WHITE)
            text(c,spec.energy+" ENERGY",x,y+cardH/2-21f,9f,spec.color,false)
            text(c,"TAP TO CHANGE",x,y+cardH/2+3f,9f,Color.GRAY,false)
        }
        button(c,"BACK",cx-75,height-48f,110f,42f,false)
        button(c,"START MATCH",cx+75,height-48f,140f,42f)
    }
    private fun drawBlockCharacter(c:Canvas,x:Float,y:Float,s:CharacterSpec){
        val heat=s.key=="heat";val skin=if(heat)Color.rgb(255,180,65) else Color.rgb(231,197,177)
        val head=RectF(x-25,y-48,x+25,y-5);paint.color=skin;c.drawRect(head,paint)
        paint.color=if(heat)Color.rgb(240,75,33) else Color.rgb(235,239,250)
        c.drawRect(x-28,y-55,x+28,y-43,paint)
        if(!heat){paint.color=Color.rgb(24,26,48);c.drawRect(x-25,y-21,x+25,y-11,paint)}
        else{paint.color=Color.rgb(255,100,30);c.drawRect(x-25,y-62,x-12,y-48,paint);c.drawRect(x+12,y-62,x+25,y-48,paint)}
        paint.color=if(heat)Color.rgb(222,75,35) else Color.rgb(37,42,76);c.drawRect(x-29,y,x+29,y+56,paint)
        paint.color=Color.rgb(20,24,39);c.drawRect(x-27,y+56,x-6,y+72,paint);c.drawRect(x+6,y+56,x+27,y+72,paint)
    }
    private fun startMatch(){
        fighters.clear();projectiles.clear();particles.clear();messages.clear();winner="";paused=false;frame=0
        picks.forEachIndexed{i,s->fighters.add(Fighter(s,x=cx+(if(i==0)-1 else 1)*radius*.48f,y=cy+(if(i==0)-1 else 1)*radius*.16f,vx=if(i==0)155f else -145f,vy=if(i==0)-105f else 115f))}
        screen=2;say("MATCH START · "+picks[0].name+" VS "+picks[1].name,System.currentTimeMillis(),Color.WHITE)
    }
    private fun say(s:String,now:Long,color:Int){
        if(messages.size>=3)messages.removeAt(0)
        messages.add(FeedMessage(s,color,now))
    }
    private fun burst(x:Float,y:Float,color:Int,n:Int=12){repeat(n){val a=random.nextFloat()*Math.PI*2;val v=35f+random.nextFloat()*180f;particles.add(Particle(x,y,cos(a).toFloat()*v,sin(a).toFloat()*v,.55f,color))}}
    private fun damage(target:Fighter,amount:Float,label:String,source:Fighter,now:Long){
        if(target.shield){say("INFINITY BLOCKED "+label,now,target.spec.color);return}
        target.hp=(target.hp-amount).coerceAtLeast(0f);say("$label  -${amount.toInt()} HP",now,source.spec.color);burst(target.x,target.y,source.spec.color)
    }
    private fun cast(i:Int,name:String,now:Long){
        val f=fighters[i];val e=fighters[1-i];val d=hypot(e.x-f.x,e.y-f.y)
        if(f.spec.key=="gojo"){
            when(name){
                "Infinity"->{if(f.energy>=4&&!f.shield){f.energy-=4;f.shield=true;say("INFINITY · ATTACKS NEGATED",now,f.spec.color);burst(f.x,f.y,f.spec.color,20)}}
                "Blue"->{if(f.energy>=10&&d<radius*.85f){f.energy-=10;e.stun=10f;e.vx*=.08f;e.vy*=.08f;say("BLUE · TARGET CONTROLLED FOR 10s",now,f.spec.color);burst(e.x,e.y,f.spec.color,22)}}
                "Red"->{if(f.energy>=6){f.energy-=6;damage(e,20f,"RED",f,now);if(f.shield)f.shield=false}}
            }
        }else{
            when(name){
                "Fireball"->{if(f.energy>=5){f.energy-=5;val a=atan2(e.y-f.y,e.x-f.x);projectiles.add(Projectile(f.x,f.y,cos(a)*440f,sin(a)*440f,i,15f,2.2f));say("HEATBLAST LAUNCHES FIREBALL",now,f.spec.color)}}
                "Ember Aura"->{if(f.energy>=10){f.energy-=10;f.aura=3f;f.burnAt=now+1000;f.burnStacks=1;say("EMBER AURA ACTIVATED",now,f.spec.color);burst(f.x,f.y,f.spec.color,24)}}
                "Shockwave"->{if(f.energy>=8){f.energy-=8;damage(e,10f,"SHOCKWAVE",f,now)}}
            }
        }
    }
    private fun choose(i:Int,now:Long){
        val f=fighters[i];val e=fighters[1-i];val d=hypot(e.x-f.x,e.y-f.y)
        if(f.spec.key=="gojo"){
            if(f.shield){if(f.energy>=6){f.shield=false;cast(i,"Red",now)}else if(f.energy>=10){f.shield=false;cast(i,"Blue",now)};return}
            if(f.energy>=10&&d<radius*.85f&&random.nextFloat()<.38f)cast(i,"Blue",now)
            else if(f.energy>=4&&!f.shield&&random.nextFloat()<.35f)cast(i,"Infinity",now)
            else if(f.energy>=6&&d<radius)cast(i,"Red",now)
        }else{
            if(f.energy>=10&&random.nextFloat()<.34f)cast(i,"Ember Aura",now)
            else if(f.energy>=5&&d<radius&&random.nextFloat()<.55f)cast(i,"Fireball",now)
            else if(f.energy>=8)cast(i,"Shockwave",now)
        }
    }
    private fun update(dt:Float,now:Long){
        frame++
        fighters.forEachIndexed{i,f->
            if(f.hp<=0)return@forEachIndexed
            if(f.stun>0)f.stun=(f.stun-dt).coerceAtLeast(0f)
            if(frame%46==i*17){f.vx=(f.vx+random.nextFloat()*130f-65f).coerceIn(-245f,245f);f.vy=(f.vy+random.nextFloat()*130f-65f).coerceIn(-245f,245f)}
            if(f.stun>0){f.vx*=.97f;f.vy*=.97f}
            f.x+=f.vx*dt;f.y+=f.vy*dt
            val dx=f.x-cx;val dy=f.y-cy;val d=hypot(dx,dy)
            if(d>radius-23f){
                val nx=dx/d;val ny=dy/d;f.x=cx+nx*(radius-23f);f.y=cy+ny*(radius-23f)
                val dot=f.vx*nx+f.vy*ny;f.vx-=2*dot*nx;f.vy-=2*dot*ny
                f.vx+=random.nextFloat()*24f-12f;f.vy+=random.nextFloat()*24f-12f
                f.energy=(f.energy+1f).coerceAtMost(15f);burst(f.x,f.y,f.spec.color,7)
                say("+1 "+f.spec.energy+" ENERGY",now,f.spec.color);choose(i,now)
            }
            if(hypot(f.vx,f.vy)<85f){f.vx+=random.nextFloat()*40f-20f;f.vy+=random.nextFloat()*40f-20f}
            if(f.aura>0){
                f.aura=(f.aura-dt).coerceAtLeast(0f);val enemy=fighters[1-i]
                if(hypot(enemy.x-f.x,enemy.y-f.y)<radius*.19f&&now>=f.burnAt){
                    f.burnAt=now+1000L
                    val damage=(2*f.burnStacks).coerceAtMost(12).toFloat()
                    damage(enemy,damage,"EMBER BURN",f,now);f.burnStacks=(f.burnStacks+1).coerceAtMost(6)
                }
            }
        }
        // Fighters have compact circular hitboxes and exchange momentum on contact.
        val first=fighters[0];val second=fighters[1]
        if(first.hp>0f&&second.hp>0f){
            val dx=second.x-first.x;val dy=second.y-first.y
            val dist=hypot(dx,dy).coerceAtLeast(.001f);val minDist=46f
            if(dist<minDist){
                val nx=dx/dist;val ny=dy/dist;val overlap=minDist-dist
                first.x-=nx*overlap*.5f;first.y-=ny*overlap*.5f
                second.x+=nx*overlap*.5f;second.y+=ny*overlap*.5f
                val relative=(second.vx-first.vx)*nx+(second.vy-first.vy)*ny
                if(relative<0f){
                    val impulse=-1.82f*relative/2f
                    first.vx-=impulse*nx;first.vy-=impulse*ny
                    second.vx+=impulse*nx;second.vy+=impulse*ny
                }
                burst((first.x+second.x)/2f,(first.y+second.y)/2f,Color.WHITE,5)
            }
        }
        val shotIt=projectiles.iterator()
        while(shotIt.hasNext()){
            val s=shotIt.next();s.x+=s.vx*dt;s.y+=s.vy*dt;s.life-=dt
            val target=fighters[1-s.owner]
            if(hypot(s.x-target.x,s.y-target.y)<26f&&target.hp>0){damage(target,s.damage,"FIREBALL",fighters[s.owner],now);burst(s.x,s.y,HEAT.color);shotIt.remove()}
            else if(s.life<=0)shotIt.remove()
        }
        val pi=particles.iterator()
        while(pi.hasNext()){val p=pi.next();p.x+=p.vx*dt;p.y+=p.vy*dt;p.life-=dt;if(p.life<=0)pi.remove()}
        if(fighters[0].hp<=0)finish(fighters[1].spec.name,now)
        else if(fighters[1].hp<=0)finish(fighters[0].spec.name,now)
    }
    private fun finish(name:String,now:Long){if(winner.isNotEmpty())return;winner=name;say("$name WINS THE MATCH",now,Color.WHITE)}
    private fun drawMatch(c:Canvas,now:Long){
        background(c)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=5f;paint.color=Color.argb(175,165,180,230);c.drawCircle(cx,cy,radius,paint)
        paint.strokeWidth=1f;paint.color=Color.argb(55,210,220,255);c.drawCircle(cx,cy,radius-10,paint);paint.style=Paint.Style.FILL
        fighters.forEach{f->if(f.aura>0){paint.color=Color.argb(35,255,90,30);c.drawCircle(f.x,f.y,radius*.19f,paint);paint.style=Paint.Style.STROKE;paint.strokeWidth=3f;paint.color=HEAT.color;c.drawCircle(f.x,f.y,radius*.19f,paint);paint.style=Paint.Style.FILL}}
        projectiles.forEach{s->paint.color=Color.rgb(255,183,65);c.drawRect(s.x-6,s.y-6,s.x+6,s.y+6,paint)}
        particles.forEach{p->paint.color=p.color;paint.alpha=(255*(p.life/.55f).coerceIn(0f,1f)).toInt();c.drawRect(p.x,p.y,p.x+4,p.y+4,paint);paint.alpha=255}
        fighters.forEachIndexed{i,f->drawFighter(c,f,i)}
        drawTopHud(c)
        drawFeed(c,now)
        button(c,if(paused)"RESUME" else "Ⅱ PAUSE",76f,height-32f,112f,42f,false)
        button(c,"EXIT",width-65f,height-32f,90f,42f,false)
        if(paused||winner.isNotEmpty()||showInfo)drawOverlay(c)
    }
    private fun drawFighter(c:Canvas,f:Fighter,i:Int){
        val x=f.x.roundToInt().toFloat();val y=f.y.roundToInt().toFloat();val heat=f.spec.key=="heat"
        paint.color=Color.argb(35,Color.red(f.spec.color),Color.green(f.spec.color),Color.blue(f.spec.color));c.drawCircle(x,y,23f,paint)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;paint.color=Color.argb(190,Color.red(f.spec.color),Color.green(f.spec.color),Color.blue(f.spec.color));c.drawCircle(x,y,23f,paint);paint.style=Paint.Style.FILL
        paint.color=if(heat)Color.rgb(255,180,65) else Color.rgb(232,200,181);c.drawRect(x-13,y-25,x+13,y-3,paint)
        paint.color=if(heat)Color.rgb(242,77,35) else Color.rgb(235,239,250);c.drawRect(x-16,y-31,x+16,y-23,paint)
        if(heat){paint.color=Color.rgb(255,102,30);c.drawRect(x-16,y-39,x-7,y-27,paint);c.drawRect(x+7,y-39,x+16,y-27,paint)}
        else{paint.color=Color.rgb(24,26,48);c.drawRect(x-13,y-14,x+13,y-7,paint)}
        paint.color=if(heat)Color.rgb(222,75,35) else Color.rgb(38,43,78);c.drawRect(x-18,y,x+18,y+27,paint)
        paint.color=Color.rgb(20,24,39);c.drawRect(x-17,y+27,x-5,y+35,paint);c.drawRect(x+5,y+27,x+17,y+35,paint)
        text(c,f.spec.name.substringBefore(" "),x,y+51,10f,Color.WHITE)
        if(f.shield){paint.style=Paint.Style.STROKE;paint.strokeWidth=3f;paint.color=Color.WHITE;c.drawRect(x-23,y-44,x+23,y+41,paint);paint.style=Paint.Style.FILL}
    }
    private fun drawTopHud(c:Canvas){
        drawPlayer(c,fighters[0],16f,true)
        drawPlayer(c,fighters[1],width-16f,false)
        text(c,"MATH ARENA",cx,23f,11f,Color.LTGRAY,false)
    }
    private fun drawPlayer(c:Canvas,f:Fighter,x:Float,left:Boolean){
        val align=if(left)Paint.Align.LEFT else Paint.Align.RIGHT
        text(c,f.spec.name,x,22f,if(width<500)10f else 13f,Color.WHITE,true,align)
        val bx=if(left)x else x-145f;val by=32f;val bw=145f
        paint.color=Color.DKGRAY;c.drawRect(bx,by,bx+bw,by+7f,paint)
        paint.color=f.spec.color;c.drawRect(bx,by,bx+bw*f.hp/40f,by+7f,paint)
        text(c,"HP ${f.hp.toInt()} · ${f.spec.energy} ${f.energy.toInt()}/15",x,by+22f,9f,Color.LTGRAY,false,align)
        paint.color=Color.DKGRAY;c.drawRect(bx,by+27,bx+bw,by+32,paint);paint.color=f.spec.color;c.drawRect(bx,by+27,bx+bw*f.energy/15f,by+32,paint)
    }
    private fun drawFeed(c:Canvas,now:Long){
        val startX=width-16f;val baseY=height-82f
        messages.forEachIndexed{index,m->
            val age=(now-m.born).coerceAtLeast(0L)
            val alpha=if(index==0&&messages.size==3)(255-(age/12).toInt()).coerceIn(90,255) else 235
            val y=baseY-(messages.size-1-index)*31f
            val boxW=min(width*.58f,285f);val boxH=25f
            paint.color=Color.argb((alpha*.78f).toInt(),16,24,41);c.drawRoundRect(startX-boxW,y-boxH,startX,y,5f,5f,paint)
            paint.color=m.color;c.drawRect(startX-boxW,y-boxH,startX-boxW+4,y,paint)
            paint.color=Color.WHITE;paint.alpha=alpha;paint.textAlign=Paint.Align.RIGHT;paint.textSize=if(width<500)9f else 11f;paint.typeface=Typeface.DEFAULT_BOLD
            val label=if(m.text.length>34)m.text.take(32)+"…" else m.text
            c.drawText(label,startX-10,y-8,paint);paint.alpha=255
        }
    }
    private fun drawOverlay(c:Canvas){
        paint.color=Color.argb(225,4,7,17);c.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint)
        val title=when{showInfo->"HOW TO PLAY";winner.isNotEmpty()->"$winner WINS";else->"PAUSED"}
        text(c,title,cx,cy-25,if(width<500)25f else 34f,Color.WHITE)
        text(c,if(showInfo)"Wall bounces grant energy. Fighters choose abilities automatically." else if(winner.isNotEmpty())"The match is complete." else "Resume the battle or return to the menu.",cx,cy+8,11f,Color.LTGRAY,false)
        button(c,if(winner.isNotEmpty())"REMATCH" else "RESUME",cx-70,cy+62,130f,44f)
        button(c,"HOME",cx+78,cy+62,100f,44f,false)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        if(e.action!=MotionEvent.ACTION_DOWN)return true
        val x=e.x;val y=e.y
        when(screen){
            0->{screen=1}
            1->{
                if(y>height-90&&x<cx){screen=0}
                else if(y>height-90){startMatch()}
                else{
                    val cardW=min(width*.41f,300f);val gap=14f
                    val leftX=cx-(cardW/2+gap/2);val rightX=cx+(cardW/2+gap/2)
                    val slot=if(abs(x-leftX)<abs(x-rightX))0 else 1
                    picks[slot]=if(picks[slot].key=="gojo")HEAT else GOJO
                }
            }
            else->{
                if(paused||winner.isNotEmpty()||showInfo){
                    if(y>cy+30&&x>cx){screen=0;paused=false;winner="";showInfo=false}
                    else if(y>cy+30){if(winner.isNotEmpty())startMatch()else{paused=false;showInfo=false}}
                    else if(showInfo)showInfo=false
                }else if(y>height-85){
                    if(x<width*.32f)paused=true else {screen=0;paused=false}
                }
            }
        }
        invalidate();return true
    }
}