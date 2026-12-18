package com.yourvpn.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourvpn.app.Phase
import de.blinkt.openvpn.R

// ---------------- 3D slab: neeche moti kinari, upar chamakti satah ----------------
@Composable
fun Slab(
    modifier: Modifier = Modifier,
    top: Color = C.s2,
    bottom: Color = C.s1,
    edge: Color = C.edge,
    radius: Dp = 22.dp,
    depth: Dp = 6.dp,
    border: Color = C.line,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val d by animateDpAsState(if (pressed && onClick != null) depth / 3 else depth, tween(90), label = "d")
    Box(modifier.padding(bottom = depth)) {
        val shape = RoundedCornerShape(radius)
        // kinari (3D ki gehrai)
        Box(
            Modifier.matchParentSize().offset(y = depth).clip(shape).background(edge)
        )
        Box(
            Modifier
                .matchParentSize()
                .offset(y = depth - d)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .border(1.dp, border, shape)
        )
        Box(
            Modifier
                .offset(y = depth - d)
                .clip(shape)
                .then(if (onClick != null) Modifier.clickable(src, null) { onClick() } else Modifier)
                .drawBehind {
                    // upar ki patli chamak
                    drawRoundRect(
                        Color.White.copy(alpha = .07f), topLeft = Offset(size.width * .04f, 1.5f),
                        size = Size(size.width * .92f, 1.5.dp.toPx()), cornerRadius = CornerRadius(2f),
                    )
                },
            content = content,
        )
    }
}

// ---------------- apne chhote nishan (koi icon library nahi) ----------------
enum class I { BACK, SEARCH, STAR, STAR_ON, REFRESH, GEAR, PLUS, CHECK, SHIELD, BOLT, GLOBE, DOWN, UP, PLAY, CLOSE, CHEV, LOCK, FILE, TRASH, CODE, CLOCK }

@Composable
fun Ico(i: I, color: Color = C.ink, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawIco(i, color) }
}

fun DrawScope.drawIco(i: I, color: Color) {
    val w = size.width; val h = size.height
    val st = Stroke(width = w * .1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(vararg pts: Float) = Path().apply { moveTo(pts[0] * w, pts[1] * h); var k = 2; while (k < pts.size) { lineTo(pts[k] * w, pts[k + 1] * h); k += 2 } }
    when (i) {
        I.BACK -> drawPath(p(.62f, .2f, .32f, .5f, .62f, .8f), color, style = st)
        I.CHEV -> drawPath(p(.4f, .22f, .68f, .5f, .4f, .78f), color, style = st)
        I.SEARCH -> { drawCircle(color, w * .28f, Offset(w * .44f, h * .44f), style = st); drawLine(color, Offset(w * .65f, h * .65f), Offset(w * .86f, h * .86f), w * .1f, StrokeCap.Round) }
        I.STAR, I.STAR_ON -> {
            val path = Path(); for (k in 0 until 10) {
                val r = if (k % 2 == 0) w * .45f else w * .2f; val a = Math.toRadians(-90.0 + k * 36)
                val x = w / 2 + r * Math.cos(a).toFloat(); val y = h * .54f + r * Math.sin(a).toFloat()
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }; path.close()
            if (i == I.STAR_ON) drawPath(path, color) else drawPath(path, color, style = Stroke(w * .08f, join = StrokeJoin.Round))
        }
        I.REFRESH -> { drawArc(color, 40f, 290f, false, Offset(w * .18f, h * .18f), Size(w * .64f, h * .64f), style = st); drawPath(p(.62f, .08f, .84f, .2f, .66f, .36f), color, style = st) }
        I.GEAR -> {
            for (k in 0 until 8) { val a = Math.toRadians(k * 45.0); drawLine(color, Offset(w / 2 + w * .3f * Math.cos(a).toFloat(), h / 2 + h * .3f * Math.sin(a).toFloat()), Offset(w / 2 + w * .44f * Math.cos(a).toFloat(), h / 2 + h * .44f * Math.sin(a).toFloat()), w * .13f, StrokeCap.Round) }
            drawCircle(color, w * .27f, style = Stroke(w * .1f)); drawCircle(color, w * .09f)
        }
        I.PLUS -> { drawLine(color, Offset(w * .5f, h * .18f), Offset(w * .5f, h * .82f), w * .11f, StrokeCap.Round); drawLine(color, Offset(w * .18f, h * .5f), Offset(w * .82f, h * .5f), w * .11f, StrokeCap.Round) }
        I.CLOSE -> { drawLine(color, Offset(w * .24f, h * .24f), Offset(w * .76f, h * .76f), w * .11f, StrokeCap.Round); drawLine(color, Offset(w * .76f, h * .24f), Offset(w * .24f, h * .76f), w * .11f, StrokeCap.Round) }
        I.CHECK -> drawPath(p(.2f, .52f, .42f, .74f, .82f, .28f), color, style = Stroke(w * .13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        I.SHIELD -> { val s = p(.5f, .08f, .86f, .22f, .82f, .56f, .5f, .92f, .18f, .56f, .14f, .22f).apply { close() }; drawPath(s, color, style = st); drawPath(p(.34f, .5f, .46f, .62f, .68f, .38f), color, style = st) }
        I.BOLT -> drawPath(p(.58f, .06f, .22f, .56f, .48f, .56f, .4f, .94f, .78f, .42f, .52f, .42f).apply { close() }, color)
        I.GLOBE -> { drawCircle(color, w * .4f, style = st); drawOval(color, Offset(w * .32f, h * .1f), Size(w * .36f, h * .8f), style = Stroke(w * .08f)); drawLine(color, Offset(w * .12f, h * .5f), Offset(w * .88f, h * .5f), w * .08f) }
        I.DOWN -> { drawLine(color, Offset(w * .5f, h * .14f), Offset(w * .5f, h * .8f), w * .12f, StrokeCap.Round); drawPath(p(.22f, .54f, .5f, .84f, .78f, .54f), color, style = Stroke(w * .12f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        I.UP -> { drawLine(color, Offset(w * .5f, h * .86f), Offset(w * .5f, h * .2f), w * .12f, StrokeCap.Round); drawPath(p(.22f, .46f, .5f, .16f, .78f, .46f), color, style = Stroke(w * .12f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        I.PLAY -> drawPath(p(.34f, .2f, .8f, .5f, .34f, .8f).apply { close() }, color)
        I.LOCK -> { drawRoundRect(color, Offset(w * .2f, h * .44f), Size(w * .6f, h * .46f), CornerRadius(w * .1f)); drawArc(color, 180f, 180f, false, Offset(w * .3f, h * .14f), Size(w * .4f, h * .5f), style = st) }
        I.FILE -> { drawPath(p(.24f, .08f, .6f, .08f, .8f, .28f, .8f, .92f, .24f, .92f).apply { close() }, color, style = st); drawLine(color, Offset(w * .38f, h * .58f), Offset(w * .66f, h * .58f), w * .08f, StrokeCap.Round); drawLine(color, Offset(w * .38f, h * .74f), Offset(w * .6f, h * .74f), w * .08f, StrokeCap.Round) }
        I.TRASH -> { drawLine(color, Offset(w * .16f, h * .24f), Offset(w * .84f, h * .24f), w * .1f, StrokeCap.Round); drawPath(p(.26f, .3f, .32f, .9f, .68f, .9f, .74f, .3f), color, style = st); drawLine(color, Offset(w * .4f, h * .1f), Offset(w * .6f, h * .1f), w * .1f, StrokeCap.Round) }
        I.CODE -> { drawPath(p(.34f, .26f, .1f, .5f, .34f, .74f), color, style = st); drawPath(p(.66f, .26f, .9f, .5f, .66f, .74f), color, style = st) }
        I.CLOCK -> { drawCircle(color, w * .4f, style = st); drawPath(p(.5f, .26f, .5f, .52f, .68f, .62f), color, style = st) }
    }
}

// ---------------- Bara 3D power button ----------------
@Composable
fun PowerButton(phase: Phase, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (c1, c2, c3, ce) = when (phase) {
        Phase.ON -> listOf(C.green1, C.green2, C.green3, C.greenEdge)
        Phase.CONNECTING -> listOf(C.blue1, C.blue2, C.blue3, C.blueEdge)
        Phase.ERROR -> listOf(C.red1, C.red2, C.red3, C.redEdge)
        Phase.OFF -> listOf(C.gold1, C.gold2, C.gold3, C.goldEdge)
    }
    val a1 by animateColorAsState(c1, tween(500), label = "a1")
    val a2 by animateColorAsState(c2, tween(500), label = "a2")
    val a3 by animateColorAsState(c3, tween(500), label = "a3")
    val ae by animateColorAsState(ce, tween(500), label = "ae")
    val inf = rememberInfiniteTransition(label = "pw")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "p")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "s")
    val breathe by inf.animateFloat(.97f, 1.03f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by animateDpAsState(if (pressed) 10.dp else 0.dp, tween(90), label = "pr")

    Box(modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2; val cy = size.height / 2 - 6.dp.toPx()
            val r = size.width * .3f
            // phailti lehrein
            if (phase != Phase.OFF) for (k in 0..2) {
                val t = (pulse + k / 3f) % 1f
                drawCircle(a2.copy(alpha = (1 - t) * .28f), r * (1f + t * .62f), Offset(cx, cy + 8.dp.toPx()), style = Stroke(2.dp.toPx()))
            }
            // halki roshni peeche
            drawCircle(Brush.radialGradient(listOf(a2.copy(alpha = .35f), Color.Transparent), Offset(cx, cy), r * 1.7f), r * 1.7f, Offset(cx, cy))
            // track ki ring
            drawCircle(C.s3, r * 1.18f, Offset(cx, cy + 10.dp.toPx()), style = Stroke(10.dp.toPx()))
            drawCircle(C.s2, r * 1.18f, Offset(cx, cy), style = Stroke(10.dp.toPx()))
            if (phase == Phase.CONNECTING) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, a1, a2), Offset(cx, cy)), spin, 120f, false,
                    Offset(cx - r * 1.18f, cy - r * 1.18f), Size(r * 2.36f, r * 2.36f), style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
            } else if (phase == Phase.ON) {
                drawCircle(a2, r * 1.18f, Offset(cx, cy), style = Stroke(10.dp.toPx()))
            }
        }
        val faceScale = if (phase == Phase.ON) breathe else 1f
        Box(
            Modifier.size(156.dp).scale(faceScale).clickable(src, null) { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val depth = 14.dp.toPx(); val pr = press.toPx()
                val r = size.width / 2 - depth / 2
                val c = Offset(size.width / 2, size.height / 2 - depth / 2)
                // saya
                drawOval(Color.Black.copy(alpha = .45f), Offset(c.x - r * .9f, c.y + r * .82f + depth), Size(r * 1.8f, r * .34f))
                // kinari
                drawCircle(ae, r, Offset(c.x, c.y + depth))
                val f = Offset(c.x, c.y + pr)
                // satah
                drawCircle(Brush.radialGradient(listOf(a1, a2, a3), Offset(f.x - r * .35f, f.y - r * .45f), r * 1.6f), r, f)
                // andar ki ring aur chamak
                drawCircle(Color.White.copy(alpha = .22f), r * .97f, f, style = Stroke(2.dp.toPx()))
                drawOval(Color.White.copy(alpha = .28f), Offset(f.x - r * .55f, f.y - r * .86f), Size(r * 1.1f, r * .42f))
                // power ka nishan
                val ic = Color(0xFF1B1300).copy(alpha = .9f)
                val ir = r * .38f
                drawArc(if (phase == Phase.OFF) ic else Color.White, -55f, 290f, false, Offset(f.x - ir, f.y - ir), Size(ir * 2, ir * 2),
                    style = Stroke(r * .13f, cap = StrokeCap.Round))
                drawLine(if (phase == Phase.OFF) ic else Color.White, Offset(f.x, f.y - ir * 1.25f), Offset(f.x, f.y - ir * .2f), r * .13f, StrokeCap.Round)
            }
        }
    }
}

// ---------------- jhanda gol dabbe mein ----------------
@Composable
fun FlagBadge(flag: String, size: Dp = 44.dp, ring: Color = C.line, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(C.s3, C.s1))).border(2.dp, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(flag, fontSize = (size.value * .5f).sp) }
}

@Composable
fun Bars(n: Int, color: Color = C.green2) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (k in 1..4) Box(Modifier.width(4.dp).height((4 + k * 3).dp).clip(RoundedCornerShape(2.dp)).background(if (k <= n) color else C.s3))
    }
}

@Composable
fun Pill(text: String, color: Color, solid: Boolean = false) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp)).background(if (solid) color else color.copy(alpha = .14f)).padding(horizontal = 7.dp, vertical = 3.dp)
    ) { Text(text, color = if (solid) Color(0xFF1B1300) else color, fontSize = 10.5.sp, fontWeight = FontWeight.Black) }
}

// ---------------- YOUR VPN ka logo: sunehri 3D dhaal ----------------
@Composable
fun Logo(size: Dp = 40.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun shield(dy: Float) = Path().apply {
            moveTo(w * .5f, h * .04f + dy); lineTo(w * .9f, h * .2f + dy); cubicTo(w * .9f, h * .62f + dy, w * .72f, h * .82f + dy, w * .5f, h * .96f + dy)
            cubicTo(w * .28f, h * .82f + dy, w * .1f, h * .62f + dy, w * .1f, h * .2f + dy); close()
        }
        drawPath(shield(0f).apply { translate(Offset(0f, h * .05f)) }, C.goldEdge)
        drawPath(shield(0f), Brush.linearGradient(listOf(C.gold1, C.gold2, C.gold3), Offset(0f, 0f), Offset(w, h)))
        drawPath(shield(0f), Color.White.copy(alpha = .35f), style = Stroke(w * .03f))
        val y = Path().apply { moveTo(w * .32f, h * .3f); lineTo(w * .5f, h * .52f); lineTo(w * .68f, h * .3f); moveTo(w * .5f, h * .52f); lineTo(w * .5f, h * .74f) }
        drawPath(y, Color(0xFF2A1A00), style = Stroke(w * .11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

// ---------------- Anees ka card (Eagle Clips jaisa) ----------------
const val CHANNEL = "https://www.youtube.com" // TODO: apna channel link yahan daalo

@Composable
fun ChannelCard(open: (String) -> Unit) {
    val inf = rememberInfiniteTransition(label = "ch")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "r")
    Slab(Modifier.fillMaxWidth(), top = Color(0xFF2A1416), bottom = Color(0xFF1A0E12), edge = Color(0xFF0E0608), border = Color(0xFF4A2326), onClick = { open(CHANNEL) }) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(C.s3, style = Stroke(3.dp.toPx()))
                        drawArc(Brush.sweepGradient(listOf(C.gold1, C.yt, C.gold2)), spin, 260f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Image(painterResource(R.drawable.shahg), "Anees", Modifier.size(48.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Box(Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(C.yt).border(2.dp, Color(0xFF1A0E12), CircleShape), contentAlignment = Alignment.Center) {
                        Ico(I.PLAY, Color.White, 9.dp)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Anees on YouTube", color = C.ink, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text("Free videos on AI tools, apps and ways to earn online", color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(12.dp))
            Slab(Modifier.fillMaxWidth(), top = Color(0xFFFF4545), bottom = C.yt, edge = C.ytEdge, border = Color.Transparent, radius = 14.dp, depth = 4.dp, onClick = { open(CHANNEL) }) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Ico(I.PLAY, Color.White, 14.dp); Spacer(Modifier.width(8.dp))
                    Text("Subscribe, it is free", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                }
            }
        }
    }
}

@Composable
fun MadeBy(open: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.clip(RoundedCornerShape(30.dp)).background(C.s1).border(1.dp, C.line, RoundedCornerShape(30.dp)).clickable { open(CHANNEL) }.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.shahg), null, Modifier.size(22.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(8.dp))
            Text("Made by ", color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text("Anees", color = C.gold2, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
            Text("  ·  Free and open source", color = C.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
