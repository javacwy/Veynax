import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AiAssistantPanel } from './shared/ai-assistant-panel';

@Component({
  imports: [RouterOutlet, AiAssistantPanel],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
}
