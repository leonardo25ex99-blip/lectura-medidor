package com.leonardo.lecturamedidor

import android.graphics.Bitmap
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class LecturasAdapter(
    private val alTocar: (Lectura) -> Unit
) : RecyclerView.Adapter<LecturasAdapter.VH>() {

    private var items: List<Pair<Lectura, Double?>> = emptyList()
    private val cache = LruCache<String, Bitmap>(40)

    fun submit(nuevos: List<Pair<Lectura, Double?>>) {
        items = nuevos
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val foto: ImageView = v.findViewById(R.id.foto)
        val medidor: TextView = v.findViewById(R.id.medidor)
        val valor: TextView = v.findViewById(R.id.valor)
        val detalle: TextView = v.findViewById(R.id.detalle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_lectura, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val (l, consumo) = items[position]
        h.medidor.text = l.medidor
        h.valor.text = Fmt.num(l.valor)
        val textoConsumo = consumo?.let {
            "  ·  Consumo: " + (if (it > 0) "+" else "") + Fmt.num(it)
        } ?: ""
        h.detalle.text = Fmt.fecha(l.fecha) + textoConsumo

        val ruta = l.foto
        val bmp = if (ruta != null) {
            cache.get(ruta) ?: Imagenes.cargar(ruta, 160)?.also { cache.put(ruta, it) }
        } else null
        if (bmp != null) {
            h.foto.scaleType = ImageView.ScaleType.CENTER_CROP
            h.foto.setImageBitmap(bmp)
        } else {
            h.foto.scaleType = ImageView.ScaleType.CENTER_INSIDE
            h.foto.setImageResource(R.drawable.ic_sin_foto)
        }
        h.itemView.setOnClickListener { alTocar(l) }
    }
}
