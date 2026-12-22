import { Component, HostListener } from '@angular/core';
import { AiChatSignalService } from './ai-chat-signal.service';
@Component({selector:'app-ai-assistant-panel',standalone:true,templateUrl:'./ai-assistant-panel.html',styleUrl:'./ai-assistant-panel.scss'})
export class AiAssistantPanel {
 constructor(readonly chat:AiChatSignalService){}
 @HostListener('document:keydown',['$event']) onKey(event:KeyboardEvent):void{if(event.ctrlKey&&event.key.toLowerCase()==='j'){event.preventDefault();this.chat.toggle();}}
}
