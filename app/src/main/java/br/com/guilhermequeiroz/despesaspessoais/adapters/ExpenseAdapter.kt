package br.com.guilhermequeiroz.despesaspessoais.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import br.com.guilhermequeiroz.despesaspessoais.databinding.ItemExpenseBinding
import br.com.guilhermequeiroz.despesaspessoais.models.Expense
import com.bumptech.glide.Glide
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseAdapter(
    private val expenses: List<Expense>,
    private val onItemClick: (Expense) -> Unit
) : RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    private val ptBR = Locale.Builder().setLanguage("pt").setRegion("BR").build()
    private val currencyFmt = NumberFormat.getCurrencyInstance(ptBR)
    private val dateFmt = SimpleDateFormat("dd/MM/yyyy", ptBR)

    inner class ExpenseViewHolder(
        private val binding: ItemExpenseBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(expense: Expense) {
            binding.tvTitle.text = expense.title
            binding.tvValue.text = currencyFmt.format(expense.value)
            binding.tvDate.text = dateFmt.format(Date(expense.date))

            val context = itemView.context

            if (!expense.imageUrl.isNullOrEmpty()) {
                Glide.with(context).load(expense.imageUrl).into(binding.ivThumbnail)
            } else {
                binding.ivThumbnail.setImageResource(android.R.drawable.ic_menu_report_image)
            }

            val lat = expense.latitude
            val lon = expense.longitude
            if (lat != null && lon != null && lat != 0.0 && lon != 0.0) {
                binding.mapView.visibility = View.VISIBLE
                binding.mapView.onCreate(null)
                
                binding.mapView.getMapAsync { googleMap ->
                    val position = LatLng(lat, lon)
                    googleMap.clear()
                    googleMap.addMarker(MarkerOptions().position(position))
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
                    binding.mapView.onResume()
                }
            } else {
                binding.mapView.visibility = View.GONE
            }

            binding.root.setOnClickListener { onItemClick(expense) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val binding = ItemExpenseBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ExpenseViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        holder.bind(expenses[position])
    }

    override fun getItemCount(): Int = expenses.size
}