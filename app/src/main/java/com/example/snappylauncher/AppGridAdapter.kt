package com.example.snappylauncher
import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.example.snappylauncher.databinding.ItemAppGridBinding

class AppGridAdapter(
    private val onAppClick: (AppEntry) -> Unit,
    private val onAppLongClick: (AppEntry) -> Boolean
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {
    private var items: List<AppUiModel> = emptyList()
    init { setHasStableIds(true) }
    override fun getItemId(position: Int): Long = items[position].entry.componentName.flattenToString().hashCode().toLong()
    fun submitList(newItems: List<AppUiModel>) { items = newItems; notifyDataSetChanged() }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder =
        AppViewHolder(ItemAppGridBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun onBindViewHolder(holder: AppViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size
    inner class AppViewHolder(private val binding: ItemAppGridBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(model: AppUiModel) {
            binding.appLabel.text = model.entry.label
            binding.appIcon.setImageBitmap(model.icon)
            binding.root.setOnClickListener { onAppClick(model.entry) }
            binding.root.setOnLongClickListener { onAppLongClick(model.entry) }
        }
    }
}
