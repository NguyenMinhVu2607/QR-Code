package com.example.qrcode.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import com.example.qrcode.R
import com.example.qrcode.base.BaseFragment
import com.example.qrcode.databinding.FragmentGenerateBinding

class GenerateFragment : BaseFragment<FragmentGenerateBinding>() {

    override fun createBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        attachToParent: Boolean
    ) = FragmentGenerateBinding.inflate(inflater, container, attachToParent)

    override fun setupView() {
        // Gán icon + text cho từng item
        binding.itemText.itemIcon.setImageResource(R.drawable.ic_text)
        binding.itemText.itemTitle.text = "Text"

        binding.itemWebsite.itemIcon.setImageResource(R.drawable.ic_website)
        binding.itemWebsite.itemTitle.text = "Website"

        binding.itemWifi.itemIcon.setImageResource(R.drawable.ic_wifi)
        binding.itemWifi.itemTitle.text = "Wi-Fi"

        binding.itemEvent.itemIcon.setImageResource(R.drawable.ic_event)
        binding.itemEvent.itemTitle.text = "Event"

        binding.itemContact.itemIcon.setImageResource(R.drawable.ic_contact)
        binding.itemContact.itemTitle.text = "Contact"

        binding.itemBusiness.itemIcon.setImageResource(R.drawable.ic_business)
        binding.itemBusiness.itemTitle.text = "Business"

        binding.itemLocation.itemIcon.setImageResource(R.drawable.ic_location)
        binding.itemLocation.itemTitle.text = "Location"

        binding.itemWhatsapp.itemIcon.setImageResource(R.drawable.ic_whatsapp)
        binding.itemWhatsapp.itemTitle.text = "WhatsApp"

        binding.itemEmail.itemIcon.setImageResource(R.drawable.ic_email)
        binding.itemEmail.itemTitle.text = "Email"

        binding.itemTwitter.itemIcon.setImageResource(R.drawable.ic_twitter)
        binding.itemTwitter.itemTitle.text = "Twitter"

        binding.itemInstagram.itemIcon.setImageResource(R.drawable.ic_instagram)
        binding.itemInstagram.itemTitle.text = "Instagram"

        binding.itemTelephone.itemIcon.setImageResource(R.drawable.ic_telephone)
        binding.itemTelephone.itemTitle.text = "Telephone"

        // Nếu muốn: setOnClickListener cho từng item
        binding.itemText.root.setOnClickListener {
            // TODO: mở màn hình tạo QR Text
        }
    }
}
