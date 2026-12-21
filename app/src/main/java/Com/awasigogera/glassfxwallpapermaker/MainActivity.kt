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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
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
    var appliedRemove by mutableStateOf<Boolean?>(null)
    var preparingFromEditor by mutableStateOf(false)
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
        var cut by remember { mutableStateOf<Cutout?>(null) }
        var error by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var retry by remember { mutableIntStateOf(0) }
        var confirmReset by remember { mutableStateOf(false) }
        if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Reset all effects?")},
            confirmButton={TextButton({model.change(Recipe(fit=model.remove));confirmReset=false}){Text("Reset")}},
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
                model.appliedRemove=null
                model.preparingFromEditor=false
                originalSize=null
                model.uri=picked
                model.page=0
                model.edit=Recipe()
                model.undo.clear()
                model.redo.clear()
                retry++
            }
        }
        LaunchedEffect(uri,retry) {
            if(uri!=null && source==null) {
                error=""
                try {
                    var size:Size?=null
                    source=withContext(Dispatchers.IO){ decode(this@MainActivity,uri,1300000){size=it} }
                    originalSize=size
                }
                catch(e:Exception){ ensureActive(); error="Cannot open this image. Choose another photo." }
            }
        }
        LaunchedEffect(uri,model.remove,source,retry) {
            if(model.remove && source!=null && cut==null) {
                error=""
                val original=source!!
                try { cut=withContext(Dispatchers.Default){ portrait(original) } }
                catch(e:Exception){ ensureActive(); error=e.message ?: "Portrait processing failed" }
                catch(e:OutOfMemoryError){ error="Not enough memory. Switch Off or choose a smaller photo." }
            }
        }
        val selected=if(model.remove) cut?.bitmap else source
        val subject=if(model.remove) cut?.bounds else null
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
        var value by remember(recipe,tool) { mutableFloatStateOf(recipe.values[tool]) }
        val liveRecipe=if(page==2 && value!=recipe.values[tool])
            recipe.copy(values=recipe.values.toMutableList().apply { set(tool,value) }) else recipe
        var preview by remember(selected,target) { mutableStateOf<Bitmap?>(null) }
        var previewRecipe by remember(selected,target) { mutableStateOf<Recipe?>(null) }
        val previewReady=preview!=null && previewRecipe==recipe && liveRecipe==recipe
        // Limit work to one preview at a time. Keep the last frame on screen
        // while a new slider value is rendering; commit a single undo step on release.
        val renderer=remember { Dispatchers.Default.limitedParallelism(1) }
        LaunchedEffect(selected,subject,liveRecipe,target,page) {
            if(selected!=null && page>=2) {
                delay(70)
                try {
                    val result=withContext(renderer){ render(selected,target.limit(900000),liveRecipe,subject) }
                    preview=result
                    previewRecipe=liveRecipe
                } catch(e:Exception){ ensureActive(); error="Preview failed. Try resetting." }
                catch(e:OutOfMemoryError){ error="Not enough memory for the preview." }
            }
        }
        fun back() {
            if(!busy) {
                compare=false
                error=""
                if(page==1) {
                    model.remove=model.appliedRemove ?: false
                    model.page=if(model.preparingFromEditor) 2 else 0
                    model.preparingFromEditor=false
                } else {
                    if(page==2) model.preparingFromEditor=false
                    model.page=(page-1).coerceAtLeast(0)
                }
            }
        }
        BackHandler(page>0){ back() }
        fun export(action:Int) {
            if(busy || uri==null || !previewReady || !valid) return
            val exportCutout=if(model.remove) cut ?: return else null
            busy=true
            error=""
            scope.launch {
                try {
                    val saved=withContext(Dispatchers.IO) {
                        val original=decode(this@MainActivity,uri,target.w.toLong()*target.h*2)
                        try {
                            exportCutout?.let { applyMask(original,it.mask) }
                            val result=render(original,target,recipe,exportCutout?.bounds)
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
                if(source!=null) Button({model.preparingFromEditor=false;model.page=1},Modifier.fillMaxWidth()){Text("Next")}
            } else {
                // All navigation actions stay inside the available screen width.
                // For very narrow or large-font layouts, keep Export on its own row.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val compact=maxWidth<300.dp || LocalDensity.current.fontScale>1.2f
                    val undoAction={model.redo.add(recipe);model.edit=model.undo.removeAt(model.undo.lastIndex);compare=false}
                    val redoAction={model.undo.add(recipe);model.edit=model.redo.removeAt(model.redo.lastIndex);compare=false}
                    if(page==2 && !compact) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            CompactAction("Back",{back()},Modifier.weight(.9f),!busy)
                            CompactAction("Undo",undoAction,Modifier.weight(1f),model.undo.isNotEmpty())
                            CompactAction("Redo",redoAction,Modifier.weight(1f),model.redo.isNotEmpty())
                            CompactAction(if(compare)"After" else "Before",{compare=!compare},Modifier.weight(1.1f))
                            Button({compare=false;model.page=3},Modifier.weight(1.4f),
                                enabled=previewReady,contentPadding=PaddingValues(4.dp)) {
                                Text("Export",style=MaterialTheme.typography.labelLarge,maxLines=1)
                            }
                        }
                    } else {
                        Column {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                                horizontalArrangement=Arrangement.SpaceBetween) {
                                TextButton({back()},enabled=!busy){Text("Back")}
                                Text(if(page==2)"Editor" else "Export",style=MaterialTheme.typography.titleMedium)
                                if(page==2) Button({compare=false;model.page=3},enabled=previewReady){Text("Export")}
                            }
                            if(page==2) Row(Modifier.fillMaxWidth()) {
                                CompactAction("Undo",undoAction,Modifier.weight(1f),model.undo.isNotEmpty())
                                CompactAction("Redo",redoAction,Modifier.weight(1f),model.redo.isNotEmpty())
                                CompactAction(if(compare)"After" else "Before",{compare=!compare},Modifier.weight(1f))
                            }
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    val shown=if(compare) source else preview
                    if(shown!=null) Image(shown.asImageBitmap(),"Wallpaper preview",Modifier.fillMaxSize())
                    else if(error.isEmpty()) CircularProgressIndicator()
                }
                if(page==2) {
                    var templateMenu by remember { mutableStateOf(false) }
                    var toolsMenu by remember { mutableStateOf(false) }
                    var moreMenu by remember { mutableStateOf(false) }
                    // Template menu is reachable without horizontal scrolling,
                    // and the active photo adjustment is easy to find.
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            OutlinedButton({templateMenu=true},Modifier.fillMaxWidth(),
                                contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp)) {
                                Text(styles[recipe.style]+"  ▾",maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded=templateMenu,onDismissRequest={templateMenu=false}) {
                                styles.forEachIndexed { i,name ->
                                    DropdownMenuItem(text={Text(if(recipe.style==i) "✓  "+name else name)},
                                        onClick={model.change(recipe.copy(style=i));compare=false;templateMenu=false})
                                }
                            }
                        }
                        Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            FilterChip(recipe.fit,{model.change(recipe.copy(fit=true));compare=false},
                                {Text("Fit",maxLines=1)},modifier=Modifier.weight(1f))
                            FilterChip(!recipe.fit,{model.change(recipe.copy(fit=false));compare=false},
                                {Text("Fill",maxLines=1)},modifier=Modifier.weight(1f))
                        }
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        CompactAction("Opacity",{tool=0},Modifier.weight(1f))
                        CompactAction("Glass",{tool=1},Modifier.weight(1f))
                        CompactAction("Zoom",{tool=6},Modifier.weight(.85f))
                        Box(Modifier.weight(1.1f)) {
                            TextButton({toolsMenu=true},Modifier.fillMaxWidth(),
                                contentPadding=PaddingValues(0.dp)){Text("Tools ▾",maxLines=1)}
                            DropdownMenu(expanded=toolsMenu,onDismissRequest={toolsMenu=false}) {
                                controls.forEachIndexed { i,label ->
                                    DropdownMenuItem(text={Text(if(tool==i) "✓  "+label else label)},
                                        onClick={tool=i;toolsMenu=false})
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                        Text(controls[tool],color=MaterialTheme.colorScheme.onSurface)
                        Text(adjustmentValue(tool,value),color=MaterialTheme.colorScheme.primary)
                    }
                    Slider(value,{value=it;compare=false},onValueChangeFinished={
                        model.change(recipe.copy(values=recipe.values.toMutableList().apply { set(tool,value) }))
                    })
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        CompactAction("Background",{model.change(recipe.copy(bg=(recipe.bg+1)%5))},Modifier.weight(1.4f))
                        CompactAction("Regenerate",{model.change(recipe.copy(seed=recipe.seed+1))},Modifier.weight(1.2f))
                        Box(Modifier.weight(1f)) {
                            TextButton({moreMenu=true},Modifier.fillMaxWidth(),
                                contentPadding=PaddingValues(0.dp)){Text("More ▾",maxLines=1)}
                            DropdownMenu(expanded=moreMenu,onDismissRequest={moreMenu=false}) {
                                DropdownMenuItem(text={Text("Prepare photo")},onClick={model.preparingFromEditor=true;model.page=1;moreMenu=false})
                                DropdownMenuItem(text={Text("Reset all effects")},onClick={confirmReset=true;moreMenu=false})
                            }
                        }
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
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Button({export(0)},Modifier.weight(1f),enabled=valid && !busy && previewReady){Text("Save")}
                        OutlinedButton({export(4)},Modifier.weight(1f),enabled=valid && !busy && previewReady){Text("Save & share")}
                    }
                    Row(Modifier.fillMaxWidth()) {
                        CompactAction("Home",{export(1)},Modifier.weight(1f),valid && !busy && previewReady)
                        CompactAction("Lock",{export(2)},Modifier.weight(1f),valid && !busy && previewReady)
                        CompactAction("Both",{export(3)},Modifier.weight(1f),valid && !busy && previewReady)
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
                else if(selected==null) {
                    CircularProgressIndicator()
                    Text(if(model.remove) "Removing background…" else "Loading photo…")
                }
                Button({
                    if(model.appliedRemove!=model.remove) {
                        val initial=model.appliedRemove==null
                        val adjusted=recipe.copy(fit=model.remove,
                            values=recipe.values.toMutableList().apply { set(6,0f);set(7,.5f);set(8,.5f) })
                        if(initial) model.edit=adjusted else model.change(adjusted)
                        model.appliedRemove=model.remove
                    }
                    model.preparingFromEditor=false;model.page=2;error="";compare=false
                },Modifier.fillMaxWidth(),enabled=selected!=null){Text("Apply")}
            } }
        }
    }
}

@Composable
private fun CompactAction(label:String,action:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true) {
    TextButton(action,modifier,enabled=enabled,contentPadding=PaddingValues(horizontal=2.dp,vertical=4.dp)) {
        Text(label,style=MaterialTheme.typography.labelMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

private fun adjustmentValue(tool:Int,value:Float):String = when(tool) {
    3 -> (5+(value*55).toInt()).toString()+" pieces"
    4,15,16 -> ((value-.5f)*180f).toInt().toString()+"°"
    6 -> String.format(java.util.Locale.US,"%.1f×",1f+2f*value)
    else -> (value*100).toInt().toString()+"%"
}
