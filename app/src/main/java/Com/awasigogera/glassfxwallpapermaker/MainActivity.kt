package Com.awasigogera.glassfxwallpapermaker

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.*

class Project:ViewModel() {
    var uri by mutableStateOf<Uri?>(null)
    var ratio by mutableIntStateOf(0)
    var customW by mutableStateOf("1000")
    var customH by mutableStateOf("1600")
    var page by mutableIntStateOf(0)
    var remove by mutableStateOf(false)
    var edit by mutableStateOf(Recipe())
    val undo=mutableStateListOf<Recipe>()
    val redo=mutableStateListOf<Recipe>()
    fun change(next:Recipe) {
        if(next==edit) return
        if(undo.size>=80) undo.removeAt(0)
        undo.add(edit)
        redo.clear()
        edit=next
    }
}

class MainActivity:ComponentActivity() {
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        setContent {
            MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xff93e4fa),background=Color(0xff090e1c))) {
                Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) { Studio() }
            }
        }
    }

    @Composable fun Studio(model:Project=viewModel()) {
        val scope=rememberCoroutineScope()
        var originalSize by remember { mutableStateOf<Size?>(null) }
        var source by remember { mutableStateOf<Bitmap?>(null) }
        var cut by remember { mutableStateOf<Bitmap?>(null) }
        var error by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var retry by remember { mutableIntStateOf(0) }
        var confirmReset by remember { mutableStateOf(false) }
        if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Reset all effects?")},
            confirmButton={TextButton({model.change(Recipe());confirmReset=false}){Text("Reset")}},
            dismissButton={TextButton({confirmReset=false}){Text("Cancel")}})
        var compare by remember { mutableStateOf(false) }
        var tool by remember { mutableIntStateOf(0) }
        val page=model.page
        val uri=model.uri
        val recipe=model.edit
        val picker=rememberLauncherForActivityResult(PickVisualMedia()) { picked ->
            if(picked!=null) {
                source=null
                cut=null
                model.remove=false
                model.uri=picked
                model.page=0
                model.edit=Recipe()
                model.undo.clear()
                model.redo.clear()
                retry++
            }
        }
        LaunchedEffect(uri,retry) {
            if(uri!=null) {
                error=""
                try { source=withContext(Dispatchers.IO){ decode(this@MainActivity,uri,1300000){originalSize=it} } }
                catch(e:Exception){ ensureActive(); error="Cannot open this image. Choose another photo." }
            }
        }
        LaunchedEffect(uri,model.remove,source,retry) {
            if(model.remove && source!=null && cut==null) {
                error=""
                val original=source!!
                try { cut=withContext(Dispatchers.Default){ portrait(original.copy(Bitmap.Config.ARGB_8888,true)) } }
                catch(e:Exception){ ensureActive(); error=e.message ?: "Portrait processing failed" }
            }
        }
        val selected=if(model.remove) cut else source
        val display=if(android.os.Build.VERSION.SDK_INT>=30) {
            val bounds=windowManager.maximumWindowMetrics.bounds
            Size(bounds.width(),bounds.height())
        } else resources.displayMetrics.let { Size(it.widthPixels,it.heightPixels) }
        val ratios=listOf("Device","Portrait","Landscape","Original ratio","Custom")
        val cw=model.customW.toIntOrNull() ?: 0
        val ch=model.customH.toIntOrNull() ?: 0
        val valid=model.ratio!=4 || (cw in 100..8192 && ch in 100..8192)
        val requested=when(model.ratio) {
            1 -> Size(minOf(display.w,display.h),maxOf(display.w,display.h))
            2 -> Size(maxOf(display.w,display.h),minOf(display.w,display.h))
            3 -> originalSize ?: display
            4 -> if(valid) Size(cw,ch) else display
            else -> display
        }
        val target=requested.limit(minOf(8000000L,Runtime.getRuntime().maxMemory()/32))
        var preview by remember(selected,recipe,target,page) { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(selected,recipe,target,page) {
            preview=null
            if(selected!=null && page>=2) {
                delay(45)
                try { preview=withContext(Dispatchers.Default){ render(selected,target.limit(900000),recipe) } }
                catch(e:Exception){ ensureActive(); error="Preview failed. Try resetting." }
            }
        }
        fun back() {
            if(!busy) {
                compare=false
                error=""
                model.page=(model.page-1).coerceAtLeast(0)
            }
        }
        BackHandler(page>0){ back() }
        fun export(action:Int) {
            if(busy || uri==null) return
            busy=true
            error=""
            scope.launch {
                try {
                    val saved=withContext(Dispatchers.IO) {
                        val original=decode(this@MainActivity,uri,target.w.toLong()*target.h*2)
                        try {
                            if(model.remove) portrait(original)
                            val result=render(original,target,recipe)
                            try {
                                if(action==0 || action==4) save(this@MainActivity,result)
                                else { wallpaper(this@MainActivity,result,action); null }
                            } finally { result.recycle() }
                        } finally { original.recycle() }
                    }
                    if(action==4) startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type="image/png"
                        putExtra(Intent.EXTRA_STREAM,saved)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },"Share wallpaper"))
                    error=if(saved!=null) "Saved to Pictures/GlassFX" else "Wallpaper applied"
                } catch(e:Exception) { error=e.message ?: "Export failed" }
                catch(e:OutOfMemoryError) { error="Insufficient memory for export" }
                finally { busy=false }
            }
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(page<2) {
                Spacer(Modifier.weight(.3f))
                Text("Glass FX",style=MaterialTheme.typography.displayMedium,color=MaterialTheme.colorScheme.primary)
                Text("Wallpaper Maker",style=MaterialTheme.typography.titleLarge)
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    source?.let { Image(it.asImageBitmap(),"Selected photo",Modifier.fillMaxSize()) }
                    if(uri!=null && source==null && error.isEmpty()) CircularProgressIndicator()
                }
                Button({ picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },Modifier.fillMaxWidth()) {
                    Text(if(source==null) "Choose Photo" else "Change Photo")
                }
                if(source!=null) Button({model.page=1},Modifier.fillMaxWidth()){Text("Next")}
            } else {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    TextButton({back()},enabled=!busy){Text("Back")}
                    if(page==2) {
                        TextButton({model.redo.add(recipe);model.edit=model.undo.removeAt(model.undo.lastIndex)},enabled=model.undo.isNotEmpty()){Text("Undo")}
                        TextButton({model.undo.add(recipe);model.edit=model.redo.removeAt(model.redo.lastIndex)},enabled=model.redo.isNotEmpty()){Text("Redo")}
                        TextButton({compare=!compare}){Text(if(compare)"After" else "Before")}
                        Button({compare=false;model.page=3},enabled=preview!=null){Text("Export")}
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    val shown=if(compare) source else preview
                    if(shown!=null) Image(shown.asImageBitmap(),"Wallpaper preview",Modifier.fillMaxSize())
                    else if(error.isEmpty()) CircularProgressIndicator()
                }
                if(page==2) {
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        styles.forEachIndexed { i,name -> FilterChip(recipe.style==i,{model.change(recipe.copy(style=i));compare=false},{Text(name)}) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        controls.forEachIndexed { i,label -> TextButton({tool=i}){Text(label)} }
                    }
                    var value by remember(recipe,tool){ mutableFloatStateOf(recipe.values[tool]) }
                    Text(controls[tool]+"  "+(value*100).toInt()+"%")
                    Slider(value,{value=it},onValueChangeFinished={
                        model.change(recipe.copy(values=recipe.values.toMutableList().apply { set(tool,value) }))
                    })
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton({model.change(recipe.copy(bg=(recipe.bg+1)%5))}){Text("Background")}
                        TextButton({model.change(recipe.copy(fit=!recipe.fit))}){Text(if(recipe.fit)"Fill" else "Fit")}
                        TextButton({model.change(recipe.copy(seed=recipe.seed+1))}){Text("Regenerate")}
                        TextButton({confirmReset=true}){Text("Reset")}
                    }
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        ratios.forEachIndexed { i,name ->
                            FilterChip(model.ratio==i,{model.ratio=i},{Text(name)},enabled=!busy)
                        }
                    }
                    if(model.ratio==4) Row {
                        OutlinedTextField(model.customW,{model.customW=it.filter(Char::isDigit).take(4)},Modifier.weight(1f),enabled=!busy,label={Text("Width")})
                        OutlinedTextField(model.customH,{model.customH=it.filter(Char::isDigit).take(4)},Modifier.weight(1f),enabled=!busy,label={Text("Height")})
                    }
                    Text(if(valid) "%d × %d px · %.3f:1".format(target.w,target.h,target.w.toFloat()/target.h) else "Enter 100–8192 pixels per side")
                    if(originalSize?.let { it.w<target.w || it.h<target.h }==true) Text("Photo may look soft at this size")
                    if(requested!=target) Text("Size reduced for available memory")
                    if(busy) LinearProgressIndicator()
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Save","Home","Lock","Both","Save & share").forEachIndexed { i,label ->
                            TextButton({export(i)},enabled=valid && !busy && preview!=null){Text(label)}
                        }
                    }
                }
            }
            if(error.isNotEmpty() && page!=1) Text(error)
        }
        if(page==1) Dialog(onDismissRequest={back()}) {
            Card { Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("Prepare photo",style=MaterialTheme.typography.titleLarge)
                (selected ?: source)?.let { Image(it.asImageBitmap(),"Subject preview",Modifier.fillMaxWidth().height(230.dp).background(Color.DarkGray)) }
                Text("Remove background · People only")
                Row {
                    FilterChip(!model.remove,{model.remove=false;error=""},{Text("Off")})
                    Spacer(Modifier.width(10.dp))
                    FilterChip(model.remove,{model.remove=true},{Text("On")})
                }
                if(error.isNotEmpty()) { Text(error); TextButton({retry++}){Text("Retry")} }
                else if(selected==null) CircularProgressIndicator()
                Button({model.page=2;error=""},Modifier.fillMaxWidth(),enabled=selected!=null){Text("Apply")}
            } }
        }
    }
}
