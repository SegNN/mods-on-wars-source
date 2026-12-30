package com.flpv.client.ui;

public interface IFLPVChatComponent {
   int getFlpvTrimmedMessagesSize();

   int getFlpvChatScrollbarPos();

   boolean getFlpvHasNewMessageSinceScroll();

   void setFlpvChatScrollbarPos(int var1);
}
