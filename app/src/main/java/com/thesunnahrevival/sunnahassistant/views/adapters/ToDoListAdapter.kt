package com.thesunnahrevival.sunnahassistant.views.adapters

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.Frequency
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.databinding.ToDoCardViewBinding
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.views.listeners.ToDoItemInteractionListener

class ToDoListAdapter(val context: Context, val isCompletedToDos: Boolean = false) :
    PagingDataAdapter<ToDo, ToDoListAdapter.ViewHolder>(ToDo_COMPARATOR) {
    private var mListener: ToDoItemInteractionListener? = null
    private lateinit var mLayoutInflater: LayoutInflater
    private var sunriseTime: Long? = null
    private var adhanTimes: AdhanTimes? = null
    /** A row has shown "in Xm" since the last refresh, so it may need clearing. */
    private var hasShownCountdown = false

    override fun onCreateViewHolder(viewGroup: ViewGroup, i: Int): ViewHolder {
        mLayoutInflater = LayoutInflater.from(context)
        val binding = DataBindingUtil.inflate<ToDoCardViewBinding>(
            mLayoutInflater,
            R.layout.to_do_card_view, viewGroup, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int) {
        val currentToDo = getItem(position)
        currentToDo?.let { viewHolder.bind(it) }
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains(ADHAN_STATUS_PAYLOAD)) {
            getItem(position)?.let { viewHolder.bindAdhanColumn(it) }
        } else {
            super.onBindViewHolder(viewHolder, position, payloads)
        }
    }

    override fun getItemViewType(position: Int): Int {
        return R.layout.to_do_card_view
    }

    fun setOnItemInteractionListener(listener: ToDoItemInteractionListener?) {
        mListener = listener
    }

    fun deleteToDo(position: Int) {
        if (position in 0 until itemCount) {
            val toDo = getItem(position)

            toDo?.let {
                mListener?.onSwipeToDelete(position, it)

                if (it.isAutomaticPrayerTime()) {
                    notifyItemRemoved(position)
                    notifyItemInserted(position)
                } else if (it.frequency != Frequency.OneTime) {
                    notifyItemChanged(position)
                }
            }
        }
    }

    fun markAsComplete(position: Int) {
        if (position in 0 until itemCount) {
            getItem(position)?.let { mListener?.onSwipeToMarkAsComplete(it) }
        }
    }

    fun setSunriseTime(sunriseTime: Long?) {
        this.sunriseTime = sunriseTime
    }

    /**
     * @param rebind re-bind the rows already shown. Pass false when new data is about to be
     * submitted (e.g. another date), so the old rows aren't re-bound with the new date's times.
     */
    fun setAdhanTimes(adhanTimes: AdhanTimes?, rebind: Boolean = true) {
        if (isCompletedToDos) return // completed rows never show the column
        val changed = this.adhanTimes != adhanTimes
        this.adhanTimes = adhanTimes
        if (changed && rebind && itemCount > 0) {
            notifyItemRangeChanged(0, itemCount, ADHAN_STATUS_PAYLOAD)
        }
    }

    /**
     * Re-binds only the adhan column, so "in 16m" stays current. Runs while an adhan is still to
     * come, and once more after a countdown was shown, so stale text clears however long the
     * app was in the background. Otherwise it does nothing.
     */
    fun refreshAdhanStatus() {
        if ((hasUpcomingAdhan() || hasShownCountdown) && itemCount > 0) {
            hasShownCountdown = false // set again by any row that still shows a countdown
            notifyItemRangeChanged(0, itemCount, ADHAN_STATUS_PAYLOAD)
        }
    }

    /** Today's list has a customised prayer whose adhan is still to come. */
    private fun hasUpcomingAdhan(): Boolean {
        val times = adhanTimes ?: return false
        if (!times.isToday) return false
        val now = System.currentTimeMillis()
        return times.customMinusAdhanMinutes.indices.any { index ->
            val difference = times.customMinusAdhanMinutes[index]
            difference != null && difference != 0 && times.adhanAtMillis[index] > now
        }
    }

    /**
     * Inner Class
     */
    inner class ViewHolder(private val binding: ToDoCardViewBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(toDo: ToDo) {
            binding.toDo = toDo
            binding.isComplete = isCompletedToDos

            if (toDo.isAutomaticPrayerTime() && toDo.id.toString().endsWith("0")) {
                sunriseTime?.let {
                    binding.sunriseTimeInMilliSeconds = it
                }
            } else {
                binding.sunriseTimeInMilliSeconds = null
            }

            bindAdhanColumn(toDo)

            if (isCompletedToDos)
                binding.toDoTitle.paintFlags = Paint.STRIKE_THRU_TEXT_FLAG
            else
                binding.toDoTitle.paintFlags = 0
            val openDetails = View.OnClickListener { view: View ->
                mListener?.launchToDoDetailsFragment(
                    view,
                    toDo
                )
            }
            binding.cardContent.setOnClickListener(openDetails)
            binding.adhanColumn.setOnClickListener(openDetails)
            binding.markAsComplete.setOnCheckedChangeListener { buttonView, isChecked ->
                mListener?.onMarkAsComplete(buttonView.isPressed, isChecked, toDo)
            }
        }

        fun bindAdhanColumn(toDo: ToDo) {
            val column = if (toDo.isAutomaticPrayerTime() && !isCompletedToDos) {
                adhanTimes?.columnFor(prayerIndex(toDo), System.currentTimeMillis())
            } else null

            if (column == null) {
                binding.adhanColumn.visibility = View.GONE
                return
            }
            binding.adhanColumn.visibility = View.VISIBLE
            binding.adhanTime.text = formatTimeInMilliseconds(context, column.adhanAtMillis)

            val warningColor = color(R.color.adhanWarning)
            binding.adhanTime.setTextColor(
                if (column.isSetBeforeAdhan) ColorStateList.valueOf(warningColor)
                else defaultTimeColor
            )

            val minutesUntilAdhan = column.minutesUntilAdhan
            if (minutesUntilAdhan == null) {
                binding.adhanStatus.visibility = View.GONE
                return
            }
            hasShownCountdown = true
            binding.adhanStatus.visibility = View.VISIBLE
            binding.adhanStatus.text =
                context.getString(R.string.adhan_in, formatDuration(minutesUntilAdhan))
            binding.adhanStatus.setTextColor(
                if (column.isSetBeforeAdhan) warningColor else color(R.color.adhanUpcoming)
            )
        }

        private val defaultTimeColor = binding.adhanTime.textColors

        private fun color(id: Int) = ContextCompat.getColor(context, id)
    }

    private fun prayerIndex(toDo: ToDo) = (kotlin.math.abs(toDo.id) % 10)

    private fun formatDuration(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0 -> context.getString(R.string.duration_minutes, minutes)
            minutes == 0 -> context.getString(R.string.duration_hours, hours)
            else -> context.getString(R.string.duration_hours_minutes, hours, minutes)
        }
    }

    companion object {
        private const val ADHAN_STATUS_PAYLOAD = "adhan_status"
        private val ToDo_COMPARATOR = object : DiffUtil.ItemCallback<ToDo>() {
            override fun areItemsTheSame(oldItem: ToDo, newItem: ToDo): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ToDo, newItem: ToDo): Boolean {
                return oldItem == newItem
            }
        }
    }
}